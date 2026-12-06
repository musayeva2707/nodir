# Zargar: custom jewelry app (Android prototype)

This prototype is written in Kotlin and Jetpack Compose, based on the *Custom Jewelry App: Product and Design Spec*.

**What works for real:**

- **The AI designer.** It generates concepts from a brief, a photo, or a short chat.
- **The customize flow.** You can edit the design and keep its version history.
- **Pricing and matching.** Each design gets a price estimate and a list of matching masters.

Every other screen (shop, orders, friends, master tools, onboarding) is design only and uses sample data.

## Open it

1. In Android Studio (Ladybug or newer), choose **File → Open** and select this folder. Let Gradle sync. The project uses AGP 8.7 and JDK 17.
2. Optional, for live AI: add your Anthropic API key to `local.properties`. Android Studio creates this file, and git ignores it.
   ```
   ANTHROPIC_API_KEY=sk-ant-...
   ```
   You can also set the `ANTHROPIC_API_KEY` environment variable before building.
3. Run the `app` configuration on an emulator or a device running Android 8.0 (API 26) or newer.

Without a key, the studio still works. It switches to **offline concepts**: parametric SVG designs drawn on the device, and simple keyword-based edits. You can also switch to offline mode with a toggle in the studio.

> Prototype only: the key is compiled into the app. A real build must call Claude through your own backend and never ship the key.

## How the AI part works

| Piece | File |
|---|---|
| Claude client (structured JSON output, image input, refusal handling) | `ai/ClaudeDesignClient.kt` |
| Prompts and JSON schemas | `ai/Prompts.kt` |
| Generation, edits, chat, offline fallback | `ai/DesignEngine.kt` |
| SVG clean-up and instant metal/stone recolouring | `ai/SvgStyler.kt` |
| Offline parametric designs | `ai/ParametricRenderer.kt` |
| Price estimate, adjusted rating, master matching | `data/PriceEstimator.kt` |
| Studio state (brief → 4 concepts → edit → design card → masters → quotes) | `ui/studio/StudioViewModel.kt` |

- **Model and request settings:**
  - Uses `claude-opus-5-5`.
  - Concepts are generated as 4 parallel requests.
  - Server-side fallbacks are enabled, so a refused request can be retried on a fallback model.
- **Output format:** Claude returns an SVG concept plus a JSON spec.
  - The SVG paints metal with `url(#metal)` and stones with `url(#stone)`.
  - The app injects the gradients for those, so changing the metal, stone colour or stone visibility is instant and costs no AI call.
  - Changes to shape, width, size or engraving go back to Claude as an edit and are saved as a new version, with undo and redo.
- **Language:** the AI replies in the language chosen at onboarding or in Profile (Uzbek, Russian, English). The interface text is English.

## Tests

```
./gradlew test
```

The tests cover:
- The price formula, minimum order, 750 vs 585 gold, and adjusted rating.
- Matching filters and promoted slots.
- That every offline SVG is well-formed after styling.
