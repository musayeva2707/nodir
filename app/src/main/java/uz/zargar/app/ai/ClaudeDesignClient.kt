package uz.zargar.app.ai

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.BadRequestException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaBase64ImageSource
import com.anthropic.models.beta.messages.BetaContentBlockParam
import com.anthropic.models.beta.messages.BetaImageBlockParam
import com.anthropic.models.beta.messages.BetaJsonOutputFormat
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaStopReason
import com.anthropic.models.beta.messages.MessageCreateParams
import java.time.Duration

/** A picture the customer attached: a hand sketch, a photo of jewelry they like, or a symbol. */
class ImageInput(val base64Jpeg: String)

/** A turn in the design chat. Assistant turns are stored as the JSON the model returned. */
data class ChatTurn(val fromUser: Boolean, val text: String, val image: ImageInput? = null)

class DesignRefusedException(message: String) : Exception(message)
class DesignFailedException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Talks to Claude for the AI design studio.
 *
 * Prototype note: the key ships in the app via BuildConfig so the demo runs without a backend.
 * In production these calls move behind the app's own server (spec: "called only from the
 * backend so API keys never ship in the app"), with per-user limits and moderation there.
 */
class ClaudeDesignClient(apiKey: String, private val model: String) {

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey)
        .timeout(Duration.ofSeconds(150))
        .maxRetries(1)
        .build()

    // ------------------------------------------------------------------ public API

    /** One design variation (call several in parallel for the 4 results tiles). */
    fun generate(brief: DesignBrief, direction: String, images: List<ImageInput>, language: String): GeneratedDesign {
        val text = buildString {
            appendLine("Design one original piece from this brief.")
            appendLine()
            appendLine(brief.describe())
            appendLine()
            appendLine("Variation direction for this tile: $direction")
            if (images.isNotEmpty()) {
                appendLine()
                appendLine("The attached image(s) come from the customer: a hand sketch, a photo of jewelry they like, or a symbol to turn into jewelry. Follow its main shape and motif; do not copy any brand marks.")
            }
        }
        val raw = request(
            system = Prompts.designer(language),
            history = emptyList(),
            userText = text,
            images = images,
            schema = Schemas.design(withChangeSummary = false),
            maxTokens = 16000,
            effort = BetaOutputConfig.Effort.LOW,
        )
        return parseDesign(raw)
    }

    /** Edit the current design (A-05): a prompt, a suggestion chip, a control change, or a brush area. */
    fun edit(current: DesignVersion, controls: String, instruction: String, region: String?, language: String): GeneratedDesign {
        val text = buildString {
            appendLine("Here is the customer's current design.")
            appendLine("SVG:")
            appendLine(current.svg)
            appendLine()
            appendLine("Spec JSON:")
            appendLine(DesignJson.encodeToString(DesignSpec.serializer(), current.spec))
            appendLine()
            appendLine("Current direct controls: $controls")
            appendLine()
            appendLine("Change requested: $instruction")
            if (region != null) {
                appendLine("Apply the change only inside this area of the drawing (viewBox units, 0–512): $region. Leave everything outside it unchanged.")
            }
            appendLine("Keep the rest of the design the same. Return the full updated SVG and the full updated spec, and say in change_summary what you changed in one short sentence.")
        }
        val raw = request(
            system = Prompts.designer(language),
            history = emptyList(),
            userText = text,
            images = emptyList(),
            schema = Schemas.design(withChangeSummary = true),
            maxTokens = 16000,
            effort = BetaOutputConfig.Effort.LOW,
        )
        return parseDesign(raw)
    }

    /** One assistant turn of the design chat (A-06). */
    fun chat(history: List<ChatTurn>, language: String): ChatReply {
        val past = history.dropLast(1)
        val last = history.last()
        val raw = request(
            system = Prompts.chat(language),
            history = past,
            userText = last.text.ifBlank { "Here is a photo to work from." },
            images = listOfNotNull(last.image),
            schema = Schemas.chat(),
            maxTokens = 4000,
            effort = BetaOutputConfig.Effort.LOW,
        )
        return try {
            DesignJson.decodeFromString(ChatReply.serializer(), raw)
        } catch (e: Exception) {
            throw DesignFailedException("The assistant sent an answer the app couldn't read. Try again.", e)
        }
    }

    // ------------------------------------------------------------------ plumbing

    private fun parseDesign(raw: String): GeneratedDesign {
        val d = try {
            DesignJson.decodeFromString(GeneratedDesign.serializer(), raw)
        } catch (e: Exception) {
            throw DesignFailedException("The design came back incomplete. Try again.", e)
        }
        if (d.refused) throw DesignRefusedException(d.refusalReason.ifBlank { "This request can't be designed. Try changing it." })
        if (!d.svg.contains("<svg")) throw DesignFailedException("The design came back without a drawing. Try again.")
        return d.copy(svg = SvgStyler.sanitize(d.svg))
    }

    private fun request(
        system: String,
        history: List<ChatTurn>,
        userText: String,
        images: List<ImageInput>,
        schema: Map<String, Any>,
        maxTokens: Long,
        effort: BetaOutputConfig.Effort,
    ): String {
        val format = BetaJsonOutputFormat.builder()
            .schema(
                BetaJsonOutputFormat.Schema.builder()
                    .putAllAdditionalProperties(schema.mapValues { JsonValue.from(it.value) })
                    .build(),
            )
            .build()

        val builder = MessageCreateParams.builder()
            .model(model)
            .maxTokens(maxTokens)
            .system(system)
            // Refusal fallbacks: if a safety classifier declines, the server retries on a fallback model.
            .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
            .fallbacksDefault()
            .outputConfig(BetaOutputConfig.builder().effort(effort).format(format).build())

        for (turn in history) {
            if (turn.fromUser) builder.addUserMessageOfContentBlockParams(blocks(turn.text.ifBlank { "(photo)" }, listOfNotNull(turn.image)))
            else builder.addAssistantMessage(turn.text)
        }
        builder.addUserMessageOfContentBlockParams(blocks(userText, images))

        val message = try {
            client.beta().messages().create(builder.build())
        } catch (e: UnauthorizedException) {
            throw DesignFailedException("The AI key was rejected. Check ANTHROPIC_API_KEY in local.properties.", e)
        } catch (e: PermissionDeniedException) {
            throw DesignFailedException("This AI key isn't allowed to use the design model.", e)
        } catch (e: RateLimitException) {
            throw DesignFailedException("The studio is busy right now. Try again in a minute.", e)
        } catch (e: BadRequestException) {
            throw DesignFailedException("The AI couldn't take this request: ${e.message}", e)
        } catch (e: AnthropicServiceException) {
            throw DesignFailedException("The AI service had a problem (${e.statusCode()}). Try again.", e)
        } catch (e: AnthropicIoException) {
            throw DesignFailedException("No connection to the AI. Check the internet and try again.", e)
        }

        val stop = message.stopReason().orElse(null)
        if (stop == BetaStopReason.REFUSAL) {
            val why = message.stopDetails().flatMap { it.explanation() }.orElse("")
            throw DesignRefusedException(
                "The studio can't make this one${if (why.isNotBlank()) ": $why" else "."} Try describing it differently.",
            )
        }
        if (stop == BetaStopReason.MAX_TOKENS) {
            throw DesignFailedException("The design was too detailed to finish. Try a simpler description.")
        }
        val text = message.content().mapNotNull { block -> block.text().orElse(null)?.text() }.joinToString("")
        if (text.isBlank()) throw DesignFailedException("The AI sent an empty answer. Try again.")
        return text
    }

    private fun blocks(text: String, images: List<ImageInput>): List<BetaContentBlockParam> =
        images.map { img ->
            BetaContentBlockParam.ofImage(
                BetaImageBlockParam.builder()
                    .source(
                        BetaBase64ImageSource.builder()
                            .mediaType(BetaBase64ImageSource.MediaType.IMAGE_JPEG)
                            .data(img.base64Jpeg)
                            .build(),
                    )
                    .build(),
            )
        } + BetaContentBlockParam.ofText(text)
}
