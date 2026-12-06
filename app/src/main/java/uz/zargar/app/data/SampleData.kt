package uz.zargar.app.data

import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.ItemType.BRACELET
import uz.zargar.app.ai.ItemType.CHAIN
import uz.zargar.app.ai.ItemType.EARRINGS
import uz.zargar.app.ai.ItemType.PENDANT
import uz.zargar.app.ai.ItemType.RING
import uz.zargar.app.ai.ItemType.SET
import uz.zargar.app.ai.Metal
import uz.zargar.app.ai.Metal.ROSE_GOLD
import uz.zargar.app.ai.Metal.SILVER
import uz.zargar.app.ai.Metal.WHITE_GOLD
import uz.zargar.app.ai.Metal.YELLOW_GOLD

/** Sample data for the demo (spec phase 0: "customer Home with sample data", "5–8 sample masters"). */
object SampleData {

    private val goldPrices = mapOf(YELLOW_GOLD to 790_000L, ROSE_GOLD to 790_000L, WHITE_GOLD to 830_000L, SILVER to 17_000L)
    private val labour = mapOf(RING to 350_000L, EARRINGS to 450_000L, PENDANT to 300_000L, BRACELET to 600_000L, CHAIN to 380_000L, SET to 1_050_000L)
    private fun table(metalMul: Double = 1.0, labourMul: Double = 1.0, min: Long = 400_000) = PriceTable(
        metalPerGram = goldPrices.mapValues { (it.value * metalMul).toLong() },
        baseLabour = labour.mapValues { (it.value * labourMul).toLong() },
        minOrder = min,
    )
    private val allTypes = ItemType.entries.toSet()
    private val allMetals = Metal.entries.toSet()
    private val allStones = StoneKind.entries.toSet()
    private fun lead(base: Int) = mapOf(RING to base, EARRINGS to base + 2, PENDANT to base, BRACELET to base + 4, CHAIN to base + 1, SET to base + 6)

    val masters = listOf(
        Master(
            id = "m1", name = "Dilnoza Karimova", shop = "Dilnoza's Workshop", city = "Tashkent", district = "Yunusobod",
            initials = "DK", avatarColor = 0xFF1E3A5F, ratingSum = 4.9 * 126, ratingCount = 126, completedOrders = 312,
            onTimeRate = 0.97, replyHours = 1, yearsExperience = 14, pro = true,
            itemTypes = allTypes, metals = allMetals, stoneKinds = allStones,
            techniques = Technique.entries.toSet(), capacityMax = 8, activeCustomOrders = 5, leadDays = lead(10),
            deliversTo = setOf("Tashkent", "Samarkand", "Bukhara", "Namangan"),
            portfolioTags = setOf("classic", "engagement", "solitaire", "halo", "minimal"),
            prices = table(1.05, 1.2, 600_000),
            bio = "Engagement rings and fine stone setting. Trained in Tashkent and Istanbul.",
        ),
        Master(
            id = "m2", name = "Bahodir Yusupov", shop = "Samarkand Zargar", city = "Samarkand", district = "Registon",
            initials = "BY", avatarColor = 0xFF8A6420, ratingSum = 4.8 * 88, ratingCount = 88, completedOrders = 204,
            onTimeRate = 0.92, replyHours = 4, yearsExperience = 22,
            itemTypes = allTypes, metals = setOf(YELLOW_GOLD, ROSE_GOLD, SILVER), stoneKinds = allStones,
            techniques = setOf(Technique.ENGRAVING, Technique.STONE_SETTING, Technique.FILIGREE, Technique.HAND_FORGING, Technique.ENAMEL),
            capacityMax = 6, activeCustomOrders = 2, leadDays = lead(12),
            deliversTo = setOf("Tashkent", "Samarkand", "Bukhara", "Andijan", "Namangan", "Fergana"),
            portfolioTags = setOf("ornate", "uzbek", "ornament", "filigree", "girih", "statement"),
            prices = table(1.0, 1.0),
            bio = "Third-generation jeweler. Filigree and Samarkand tile motifs in gold and silver.",
        ),
        Master(
            id = "m3", name = "Malika Rashidova", shop = "Malika Atelier", city = "Tashkent", district = "Mirzo Ulug'bek",
            initials = "MR", avatarColor = 0xFF2E7D4F, ratingSum = 4.7 * 41, ratingCount = 41, completedOrders = 76,
            onTimeRate = 0.95, replyHours = 2, yearsExperience = 7, pro = true,
            itemTypes = setOf(RING, EARRINGS, PENDANT, CHAIN), metals = allMetals, stoneKinds = setOf(StoneKind.LAB_GROWN, StoneKind.CUBIC_ZIRCONIA),
            techniques = setOf(Technique.CASTING_3D, Technique.STONE_SETTING, Technique.ENGRAVING),
            capacityMax = 10, activeCustomOrders = 4, leadDays = lead(8),
            deliversTo = setOf("Tashkent", "Samarkand"),
            portfolioTags = setOf("minimal", "modern", "initials", "everyday", "lab-grown"),
            prices = table(0.98, 0.85, 350_000),
            bio = "Modern minimal pieces cast from 3D models. Lab-grown stones only.",
        ),
        Master(
            id = "m4", name = "Jasur Tursunov", shop = "Bukhara Silver House", city = "Bukhara", district = "Old City",
            initials = "JT", avatarColor = 0xFF6B6258, ratingSum = 4.6 * 63, ratingCount = 63, completedOrders = 150,
            onTimeRate = 0.88, replyHours = 6, yearsExperience = 18, makesReady = true,
            itemTypes = setOf(RING, EARRINGS, PENDANT, BRACELET, SET), metals = setOf(SILVER), stoneKinds = setOf(StoneKind.NATURAL, StoneKind.CUBIC_ZIRCONIA),
            techniques = setOf(Technique.ENGRAVING, Technique.STONE_SETTING, Technique.HAND_FORGING, Technique.ENAMEL),
            capacityMax = 7, activeCustomOrders = 3, leadDays = lead(9),
            deliversTo = setOf("Tashkent", "Samarkand", "Bukhara", "Khiva"),
            portfolioTags = setOf("ornate", "uzbek", "enamel", "bold", "statement", "turquoise"),
            prices = table(1.0, 0.8, 250_000),
            bio = "Hand-forged silver with enamel and turquoise, in the Bukhara tradition.",
        ),
        Master(
            id = "m5", name = "Nodira Aliyeva", shop = "Nodira Gold", city = "Tashkent", district = "Chilonzor",
            initials = "NA", avatarColor = 0xFFB26A00, ratingSum = 5.0 * 3, ratingCount = 3, completedOrders = 3,
            onTimeRate = 1.0, replyHours = 3, yearsExperience = 5,
            itemTypes = setOf(RING, PENDANT, EARRINGS), metals = setOf(YELLOW_GOLD, ROSE_GOLD, WHITE_GOLD), stoneKinds = allStones,
            techniques = setOf(Technique.STONE_SETTING, Technique.ENGRAVING, Technique.CASTING_3D),
            capacityMax = 4, activeCustomOrders = 1, leadDays = lead(11),
            deliversTo = setOf("Tashkent"),
            portfolioTags = setOf("classic", "heart", "gift", "initials"),
            prices = table(1.0, 0.9),
            bio = "New on Zargar. Gift pieces with initials and small stones.",
        ),
        Master(
            id = "m6", name = "Otabek Ergashev", shop = "Fergana Forge", city = "Fergana", district = "Markaz",
            initials = "OE", avatarColor = 0xFF3F1A66, ratingSum = 4.5 * 57, ratingCount = 57, completedOrders = 120,
            onTimeRate = 0.85, replyHours = 10, yearsExperience = 12, pro = true,
            itemTypes = setOf(RING, BRACELET, CHAIN), metals = setOf(YELLOW_GOLD, WHITE_GOLD, SILVER), stoneKinds = setOf(StoneKind.CUBIC_ZIRCONIA, StoneKind.NATURAL),
            techniques = setOf(Technique.HAND_FORGING, Technique.CASTING_3D, Technique.ENGRAVING, Technique.STONE_SETTING),
            capacityMax = 9, activeCustomOrders = 8, leadDays = lead(7),
            deliversTo = setOf("Tashkent", "Fergana", "Andijan", "Namangan"),
            portfolioTags = setOf("bold", "men's", "chain", "signet", "statement"),
            prices = table(0.97, 0.8),
            bio = "Signets, chains and men's pieces. Hand forged.",
        ),
        Master(
            id = "m7", name = "Sevara Nazarova", shop = "Sevara Fine Jewelry", city = "Tashkent", district = "Shayxontohur",
            initials = "SN", avatarColor = 0xFFB3261E, ratingSum = 4.85 * 210, ratingCount = 210, completedOrders = 460,
            onTimeRate = 0.96, replyHours = 2, yearsExperience = 19,
            itemTypes = allTypes, metals = setOf(YELLOW_GOLD, WHITE_GOLD, ROSE_GOLD), stoneKinds = setOf(StoneKind.NATURAL, StoneKind.LAB_GROWN),
            techniques = setOf(Technique.STONE_SETTING, Technique.ENGRAVING, Technique.CASTING_3D, Technique.FILIGREE),
            capacityMax = 12, activeCustomOrders = 9, leadDays = lead(12),
            deliversTo = setOf("Tashkent", "Samarkand", "Bukhara", "Namangan", "Andijan", "Fergana", "Khiva", "Nukus"),
            portfolioTags = setOf("classic", "halo", "three-stone", "wedding", "set", "ornate"),
            prices = table(1.1, 1.35, 900_000),
            bio = "Natural stones, wedding sets and heirloom remakes.",
        ),
        Master(
            id = "m8", name = "Aziz Qodirov", shop = "Aziz Studio", city = "Namangan", district = "Center",
            initials = "AQ", avatarColor = 0xFF0E5E57, ratingSum = 4.4 * 22, ratingCount = 22, completedOrders = 31,
            onTimeRate = 0.9, replyHours = 5, yearsExperience = 6, paused = true,
            itemTypes = setOf(RING, PENDANT), metals = setOf(SILVER, YELLOW_GOLD), stoneKinds = setOf(StoneKind.CUBIC_ZIRCONIA),
            techniques = setOf(Technique.CASTING_3D), capacityMax = 5, activeCustomOrders = 0, leadDays = lead(9),
            deliversTo = setOf("Namangan", "Tashkent"), portfolioTags = setOf("minimal", "modern"),
            prices = table(0.95, 0.75, 200_000),
            bio = "On holiday until January.",
        ),
    )

    fun master(id: String) = masters.first { it.id == id }

    val pieces = listOf(
        Piece("p1", "Halo engagement ring", "m1", RING, WHITE_GOLD, "585", 3.4, "Lab-grown diamond 5 mm, 12 × 1.3 mm", 6_850_000, variant = 1, sizes = listOf("15.5", "16", "16.5", "17", "17.5"), isNew = true, description = "A bright halo of twelve small stones around a lab-grown centre."),
        Piece("p2", "Samarkand signet", "m2", RING, YELLOW_GOLD, "585", 5.8, "None", 5_900_000, variant = 3, sizes = listOf("17", "18", "19", "20", "21"), description = "Hand-finished signet with the eight-point star from Registan tilework."),
        Piece("p3", "Teardrop earrings", "m3", EARRINGS, ROSE_GOLD, "585", 2.9, "Cubic zirconia, pear 8 × 6 mm", 3_150_000, 2_790_000, variant = 0, stoneColorIdx = 4, isNew = true),
        Piece("p4", "Girih medallion", "m2", PENDANT, YELLOW_GOLD, "585", 4.1, "Lab-grown diamond centre, 8 accents", 4_400_000, variant = 2, description = "Girih star medallion on a 45 cm cable chain."),
        Piece("p5", "Turquoise crescent", "m4", PENDANT, SILVER, "925", 6.2, "Turquoise", 690_000, variant = 3, stoneColorIdx = 6),
        Piece("p6", "Tennis bracelet", "m7", BRACELET, WHITE_GOLD, "585", 9.6, "Natural diamonds, 9 × 3 mm", 18_900_000, variant = 0, sizes = listOf("16 cm", "17 cm", "18 cm")),
        Piece("p7", "Three-stone ring", "m7", RING, YELLOW_GOLD, "750", 4.0, "Natural sapphire 6 mm, diamonds 3.5 mm", 14_200_000, variant = 2, stoneColorIdx = 2, sizes = listOf("16", "16.5", "17")),
        Piece("p8", "Petal studs", "m5", EARRINGS, YELLOW_GOLD, "585", 2.2, "Cubic zirconia", 2_350_000, variant = 3, stoneColorIdx = 1, isNew = true),
        Piece("p9", "Rope chain 50 cm", "m6", CHAIN, YELLOW_GOLD, "585", 7.4, "None", 6_300_000, variant = 1, sizes = listOf("45 cm", "50 cm", "55 cm")),
        Piece("p10", "Heart pendant", "m5", PENDANT, ROSE_GOLD, "585", 2.6, "Ruby 4 mm", 2_650_000, variant = 1, stoneColorIdx = 1, soldOut = true),
        Piece("p11", "Enamel cuff", "m4", BRACELET, SILVER, "925", 24.0, "Emerald accent", 1_450_000, variant = 2, stoneColorIdx = 3),
        Piece("p12", "Bride's crescent set", "m7", SET, YELLOW_GOLD, "585", 9.8, "Lab-grown diamonds", 12_600_000, variant = 3, isNew = true),
        Piece("p13", "Solitaire ring", "m3", RING, YELLOW_GOLD, "585", 2.8, "Lab-grown diamond 6 mm", 5_200_000, variant = 0, sizes = listOf("15", "15.5", "16", "16.5", "17")),
        Piece("p14", "Stone hoops", "m3", EARRINGS, WHITE_GOLD, "585", 3.1, "Cubic zirconia", 2_980_000, variant = 1),
    )

    fun piece(id: String) = pieces.first { it.id == id }

    private val customSteps = listOf(
        ChecklistStep("Order confirmed", true, "2 Dec", automatic = true),
        ChecklistStep("Final design sent for approval", true, "3 Dec", photoRequired = true, photos = 2),
        ChecklistStep("Design approved", true, "3 Dec", automatic = true),
        ChecklistStep("Materials bought", true, "4 Dec", photos = 1, note = "Gold 585 and a 5 mm lab-grown stone."),
        ChecklistStep("Wax or 3D model ready", true, "5 Dec", photoRequired = true, photos = 2),
        ChecklistStep("Cast in metal", false, photoRequired = true),
        ChecklistStep("Stones set and engraving done", false, photoRequired = true),
        ChecklistStep("Polished and quality checked", false, photoRequired = true),
        ChecklistStep("Purity mark applied", false, photoRequired = true),
        ChecklistStep("Final photos sent, balance requested", false, photoRequired = true),
        ChecklistStep("Packed and handed over", false, automatic = true),
    )

    val customerOrders = listOf(
        Order("o1", "#1042", true, "Halo ring for Kamola", "m1", "Aziz", RING, WHITE_GOLD, 1, 0,
            "In production", StatusKind.IN_PROGRESS, "Next: cast in metal", 7_450_000, 3_725_000, "24 December", customSteps, "Active"),
        Order("o2", "#1037", false, "Teardrop earrings", "m3", "Aziz", EARRINGS, ROSE_GOLD, 0, 4,
            "Shipped", StatusKind.IN_PROGRESS, "Courier arrives today", 2_790_000, 2_790_000, "6 December",
            listOf(ChecklistStep("Paid", true, "4 Dec"), ChecklistStep("Packed", true, "5 Dec", photos = 1), ChecklistStep("Shipped", true, "6 Dec"), ChecklistStep("Delivered", false)), "Active"),
        Order("o3", "#0988", false, "Samarkand signet", "m2", "Aziz", RING, YELLOW_GOLD, 3, 0,
            "Completed", StatusKind.DONE, "Leave a review", 5_900_000, 5_900_000, "12 November",
            listOf(ChecklistStep("Paid", true, "8 Nov"), ChecklistStep("Packed", true, "9 Nov"), ChecklistStep("Shipped", true, "10 Nov"), ChecklistStep("Delivered", true, "12 Nov")), "Completed"),
        Order("o4", "#0951", true, "Crescent pendant", "m4", "Aziz", PENDANT, SILVER, 3, 6,
            "Cancelled", StatusKind.CANCELLED, "Deposit refunded", 900_000, 0, "—", customSteps.take(3), "Cancelled"),
    )

    fun order(id: String) = (customerOrders + masterOrders).first { it.id == id }

    val masterOrders = listOf(
        Order("mo1", "#1042", true, "Halo ring", "m1", "Aziz", RING, WHITE_GOLD, 1, 0,
            "In production", StatusKind.IN_PROGRESS, "Cast in metal", 7_450_000, 3_725_000, "24 Dec", customSteps, "In progress"),
        Order("mo2", "#1046", true, "Girih pendant", "m1", "Malika", PENDANT, YELLOW_GOLD, 2, 0,
            "Design approval", StatusKind.ACTION, "Send the final design", 4_900_000, 2_450_000, "29 Dec",
            customSteps.map { it.copy(done = false, date = "", photos = 0, note = "") }.mapIndexed { i, s -> if (i == 0) s.copy(done = true, date = "5 Dec") else s }, "Needs action"),
        Order("mo3", "#1039", false, "Solitaire ring", "m1", "Kamola", RING, YELLOW_GOLD, 0, 0,
            "Paid", StatusKind.ACTION, "Pack and book a courier", 5_200_000, 5_200_000, "7 Dec",
            listOf(ChecklistStep("Paid", true, "5 Dec"), ChecklistStep("Packed", false, photoRequired = true), ChecklistStep("Shipped", false), ChecklistStep("Delivered", false)), "Needs action", late = true),
        Order("mo4", "#1031", true, "Three-stone ring", "m1", "Jasur", RING, ROSE_GOLD, 2, 2,
            "Ready, balance due", StatusKind.ACTION, "Waiting for balance", 9_800_000, 4_900_000, "5 Dec",
            customSteps.mapIndexed { i, s -> if (i < 10) s.copy(done = true, date = "${20 + i % 10} Nov") else s }, "Ready to ship"),
        Order("mo5", "#1012", false, "Petal studs", "m1", "Nilufar", EARRINGS, YELLOW_GOLD, 3, 1,
            "Completed", StatusKind.DONE, "5-star review", 2_350_000, 2_350_000, "20 Nov",
            listOf(ChecklistStep("Paid", true), ChecklistStep("Packed", true), ChecklistStep("Shipped", true), ChecklistStep("Delivered", true)), "Completed"),
    )

    val quoteRequests = listOf(
        QuoteRequestCard("q1", "Kamola", RING, ROSE_GOLD, 1, "Ring · Rose gold 585 · 1 + 12 stones", "6 000 000 – 8 000 000 so'm", "by 28 Dec", "6 900 000 – 7 450 000 so'm", "Reply within 18 h"),
        QuoteRequestCard("q2", "Sardor", PENDANT, YELLOW_GOLD, 2, "Pendant · Gold 585 · girih star", "up to 5 000 000 so'm", "by 15 Jan", "3 950 000 – 4 380 000 so'm", "Reply within 6 h"),
        QuoteRequestCard("q3", "Madina", EARRINGS, WHITE_GOLD, 3, "Earrings · White gold 585 · 14 stones", "any", "no date", "3 300 000 – 3 720 000 so'm", "Open request", openToAll = true),
    )

    val friends = listOf(
        Friend("f1", "Kamola", "K", 0xFFB3261E, "12 December", 6, true, listOf("Halo engagement ring", "Teardrop earrings")),
        Friend("f2", "Jasur", "J", 0xFF1E3A5F, "3 January", 28, true, listOf("Samarkand signet")),
        Friend("f3", "Nilufar", "N", 0xFF2E7D4F, "Not shared", null, false, listOf("Petal studs", "Heart pendant")),
        Friend("f4", "Sardor", "S", 0xFF8A6420, "21 March", 105, false, emptyList()),
        Friend("f5", "Madina", "M", 0xFF3F1A66, "8 April", 123, true, listOf("Girih medallion")),
    )

    val notifications = listOf(
        Notification("Wax model ready", "Dilnoza's Workshop finished the wax model for your ring. See the photos.", "2 h", true),
        Notification("Your earrings are on their way", "Courier arriving today. Your code: 4821.", "5 h", true),
        Notification("Kamola's birthday is next week", "Her size is saved. Gift something?", "1 d", false),
        Notification("Quote received", "Dilnoza's Workshop quoted 7 450 000 so'm, ready by 24 December.", "4 d", false),
        Notification("How is your signet?", "Rate Samarkand Zargar.", "3 w", false),
    )
}
