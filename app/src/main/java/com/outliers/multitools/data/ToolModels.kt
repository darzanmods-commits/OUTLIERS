package com.outliers.multitools.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.ui.graphics.vector.ImageVector

enum class Division(
    val code: String,
    val kanji: String,
    val shortTitle: String
) {
    ALL("00", "総長", "ALL"),
    AI("01", "壱番", "AI"),
    MEDIA("02", "弐番", "MEDIA"),
    VISUAL("03", "参番", "VISUAL"),
    CODE("04", "肆番", "CODE"),
    RECON("05", "伍番", "RECON"),
    RAW("06", "陸番", "RAW")
}

enum class OutputKind {
    CHAT,
    IMAGE,
    AUDIO,
    LOGO_GRID,
    FONT_WALL,
    TERMINAL,
    DOWNLOADER,
    TRANSLATION,
    SHORTENER,
    STALKER,
    MANGA_LIST,
    YT_SEARCH,
    WEATHER_SPORTS,
    EMOJI_FUSION,
    JSON_RAW
}

data class InputSpec(
    val key: String,
    val label: String,
    val hint: String,
    val multiline: Boolean = false,
    val defaultValue: String = ""
)

data class EngineVariant(
    val id: String,
    val label: String,
    val path: String,
    val paramMap: Map<String, String> = emptyMap(),
    val staticParams: Map<String, String> = emptyMap(),
    val directMedia: String? = null // "image" or "audio" if endpoint streams raw bytes
)

data class QuickPreset(
    val label: String,
    val values: Map<String, String>
)

data class ToolDefinition(
    val id: String,
    val indexNum: String,
    val kanji: String,
    val division: Division,
    val title: String,
    val specTag: String,
    val icon: ImageVector,
    val outputKind: OutputKind,
    val variants: List<EngineVariant>,
    val inputs: List<InputSpec>,
    val presets: List<QuickPreset> = emptyList()
)

data class RawEndpointSample(
    val tag: String,
    val label: String,
    val path: String,
    val params: Map<String, String>
)

object ToolsRepository {

    val tools: List<ToolDefinition> = listOf(
        // ==================== 01 AI ====================
        ToolDefinition(
            id = "ai_chat",
            indexNum = "01",
            kanji = "智",
            division = Division.AI,
            title = "AI CHAT",
            specTag = "7 MODELS",
            icon = Icons.Outlined.Forum,
            outputKind = OutputKind.CHAT,
            variants = listOf(
                EngineVariant("gemini", "Gemini", "/ai/gemini", mapOf("prompt" to "prompt")),
                EngineVariant("deepseek", "DeepSeek V4", "/ai/deepseek-v4-flash", mapOf("prompt" to "text")),
                EngineVariant("gpt5", "GPT-5", "/ai/aiserv", mapOf("prompt" to "prompt")),
                EngineVariant("qwen", "Qwen 3.8", "/ai/qwen3-8-27b", mapOf("prompt" to "text")),
                EngineVariant("glm", "GLM 5.3", "/ai/glm-5-3-flash", mapOf("prompt" to "text")),
                EngineVariant("mistral", "Mistral L4", "/ai/mistral-large-4-1t-a52b", mapOf("prompt" to "text")),
                EngineVariant("muslim", "MuslimAI", "/ai/muslimai", mapOf("prompt" to "prompt"))
            ),
            inputs = listOf(
                InputSpec("prompt", "PROMPT", "Ketik instruksi...", multiline = true)
            ),
            presets = listOf(
                QuickPreset("Arsitektur Kotlin", mapOf("prompt" to "Ringkas pola MVVM terbaik untuk Jetpack Compose Android.")),
                QuickPreset("Toman Lore", mapOf("prompt" to "Sebutkan struktur 5 divisi utama Tokyo Manji Gang secara singkat.")),
                QuickPreset("Algoritma", mapOf("prompt" to "Jelaskan perbedaan BFS dan DFS dalam 4 poin padat."))
            )
        ),
        ToolDefinition(
            id = "ai_art",
            indexNum = "02",
            kanji = "絵",
            division = Division.AI,
            title = "ART FORGE",
            specTag = "ZIMAGE · HD",
            icon = Icons.Outlined.AutoAwesome,
            outputKind = OutputKind.IMAGE,
            variants = listOf(
                EngineVariant("zimage", "ZImage", "/ai/zimage", mapOf("prompt" to "prompt")),
                EngineVariant("swift", "SwiftImg", "/ai/chatpro-image", mapOf("prompt" to "prompt"), directMedia = "image"),
                EngineVariant("artly", "Artly", "/ai/artly", mapOf("prompt" to "prompt"), directMedia = "image"),
                EngineVariant("toon", "ToonMe", "/ai/toonme", mapOf("prompt" to "prompt"), directMedia = "image"),
                EngineVariant("genimg", "GenHD", "/ai/genimage", mapOf("prompt" to "prompt"), mapOf("width" to "1024", "height" to "1024"), directMedia = "image")
            ),
            inputs = listOf(
                InputSpec(
                    "prompt",
                    "VISUAL PROMPT",
                    "Describe scene in English...",
                    multiline = true,
                    defaultValue = "Minimalist anime illustration of black vintage motorcycle in rainy Shibuya night, crimson and gold ink contrast"
                )
            ),
            presets = listOf(
                QuickPreset("Shibuya Bike", mapOf("prompt" to "Minimalist anime illustration of black vintage motorcycle in rainy Shibuya night, crimson and gold ink contrast")),
                QuickPreset("Dragon Coat", mapOf("prompt" to "Anime warrior back silhouette wearing black long coat with gold dragon embroidery, stark manga ink")),
                QuickPreset("Clockwork", mapOf("prompt" to "Shattered brass pocket watch floating in dark void, seinei manga cover style"))
            )
        ),
        ToolDefinition(
            id = "code_sensei",
            indexNum = "03",
            kanji = "解",
            division = Division.AI,
            title = "CODE AI",
            specTag = "EXPLAIN · BUGS",
            icon = Icons.Outlined.Code,
            outputKind = OutputKind.TERMINAL,
            variants = listOf(
                EngineVariant("explain", "Explain", "/ai/explaincode", mapOf("code" to "code")),
                EngineVariant("bugs", "BugScan", "/ai/detectbugs", mapOf("code" to "code")),
                EngineVariant("convert", "To Python", "/ai/convertcode", mapOf("code" to "code"), mapOf("target" to "Python")),
                EngineVariant("to_kt", "To Kotlin", "/ai/convertcode", mapOf("code" to "code"), mapOf("target" to "Kotlin"))
            ),
            inputs = listOf(
                InputSpec(
                    "code",
                    "SOURCE CODE",
                    "Paste code...",
                    multiline = true,
                    defaultValue = "fun fib(n: Int): Int = if (n <= 1) n else fib(n - 1) + fib(n - 2)"
                )
            ),
            presets = listOf(
                QuickPreset("Fibonacci", mapOf("code" to "fun fib(n: Int): Int = if (n <= 1) n else fib(n - 1) + fib(n - 2)")),
                QuickPreset("Bug Loop", mapOf("code" to "function sum(a){ let s=0; for(let i=0;i<=a.length;i++) s+=a[i]; return s; }"))
            )
        ),

        // ==================== 02 MEDIA ====================
        ToolDefinition(
            id = "yt_stream",
            indexNum = "04",
            kanji = "音",
            division = Division.MEDIA,
            title = "YT STREAM",
            specTag = "MP3 · MP4",
            icon = Icons.Outlined.PlayCircle,
            outputKind = OutputKind.DOWNLOADER,
            variants = listOf(
                EngineVariant("ytmp3", "Audio M4A", "/download/ytmp3", mapOf("url" to "url")),
                EngineVariant("ytmp4", "Video MP4", "/download/ytmp4", mapOf("url" to "url")),
                EngineVariant("ytdlv2", "Multi V2", "/download/ytdlv2", mapOf("url" to "url")),
                EngineVariant("ytinfo", "Metadata", "/download/ytinfo", mapOf("url" to "url"))
            ),
            inputs = listOf(
                InputSpec(
                    "url",
                    "YOUTUBE URL",
                    "https://youtube.com/watch?v=...",
                    defaultValue = "https://www.youtube.com/watch?v=O1bhZgkC4Gw"
                )
            ),
            presets = listOf(
                QuickPreset("Cry Baby OP", mapOf("url" to "https://www.youtube.com/watch?v=O1bhZgkC4Gw")),
                QuickPreset("TR Creditless", mapOf("url" to "https://www.youtube.com/watch?v=2qbHikwRimU"))
            )
        ),
        ToolDefinition(
            id = "social_dl",
            indexNum = "05",
            kanji = "影",
            division = Division.MEDIA,
            title = "SOCIAL DL",
            specTag = "TIKTOK · IG · ZIP",
            icon = Icons.Outlined.Download,
            outputKind = OutputKind.DOWNLOADER,
            variants = listOf(
                EngineVariant("tiktok", "TikTok V2", "/download/tiktokv2", mapOf("url" to "url")),
                EngineVariant("ig", "Instagram", "/download/igv2", mapOf("url" to "url")),
                EngineVariant("spotify", "Spotify", "/download/spotify", mapOf("url" to "url")),
                EngineVariant("soundcloud", "SoundCloud", "/download/soundcloudv2", mapOf("url" to "url")),
                EngineVariant("github", "GitHub ZIP", "/download/github", mapOf("url" to "url")),
                EngineVariant("mediafire", "MediaFire", "/download/mediafire", mapOf("url" to "url"))
            ),
            inputs = listOf(
                InputSpec(
                    "url",
                    "MEDIA / REPO URL",
                    "https://...",
                    defaultValue = "https://github.com/square/okhttp"
                )
            ),
            presets = listOf(
                QuickPreset("OkHttp Repo", mapOf("url" to "https://github.com/square/okhttp"))
            )
        ),
        ToolDefinition(
            id = "voice_tts",
            indexNum = "06",
            kanji = "声",
            division = Division.MEDIA,
            title = "VOICE TTS",
            specTag = "JP · ID · EN",
            icon = Icons.Outlined.GraphicEq,
            outputKind = OutputKind.AUDIO,
            variants = listOf(
                EngineVariant("ja", "Japanese", "/tts/tts-ja", mapOf("text" to "text"), directMedia = "audio"),
                EngineVariant("id", "Indonesia", "/tts/tts-id", mapOf("text" to "text"), directMedia = "audio"),
                EngineVariant("en", "English", "/tts/tts-en", mapOf("text" to "text"), directMedia = "audio"),
                EngineVariant("amy", "Amy US", "/tts/amy", mapOf("text" to "text"), directMedia = "audio"),
                EngineVariant("arthur", "Arthur UK", "/tts/arthur", mapOf("text" to "text"), directMedia = "audio"),
                EngineVariant("robo", "RoboSoft", "/tts/tts-robosoft-one", mapOf("text" to "text"), directMedia = "audio")
            ),
            inputs = listOf(
                InputSpec(
                    "text",
                    "SPEECH TEXT",
                    "Teks suara...",
                    multiline = true,
                    defaultValue = "東京卍會、出陣！"
                )
            ),
            presets = listOf(
                QuickPreset("Toman JP", mapOf("text" to "東京卍會、出陣！")),
                QuickPreset("Salam ID", mapOf("text" to "Sistem Multi Tools aktif sepenuhnya.")),
                QuickPreset("System EN", mapOf("text" to "Shibuya command link established."))
            )
        ),

        // ==================== 03 VISUAL ====================
        ToolDefinition(
            id = "logo_forge",
            indexNum = "07",
            kanji = "旗",
            division = Division.VISUAL,
            title = "LOGO 24X",
            specTag = "24 STYLES",
            icon = Icons.Outlined.Palette,
            outputKind = OutputKind.LOGO_GRID,
            variants = listOf(
                EngineVariant("pack24", "24x Pack", "/imagecreator/flaming-text", mapOf("text" to "text")),
                EngineVariant("neonglitch", "NeonGlitch", "/neonglitch", mapOf("text" to "text"), directMedia = "image"),
                EngineVariant("gold", "Gold 3D", "/luxurygold", mapOf("text" to "text"), directMedia = "image"),
                EngineVariant("graffiti", "Graffiti", "/cartoonstyle", mapOf("text" to "text"), directMedia = "image"),
                EngineVariant("pixel", "PixelGlitch", "/pixelglitch", mapOf("text" to "text"), directMedia = "image")
            ),
            inputs = listOf(
                InputSpec("text", "BRAND / EMBLEM TEXT", "TOMAN", defaultValue = "TOMAN")
            ),
            presets = listOf(
                QuickPreset("TOMAN", mapOf("text" to "TOMAN")),
                QuickPreset("OUTLIERS", mapOf("text" to "OUTLIERS")),
                QuickPreset("VALHALLA", mapOf("text" to "VALHALLA"))
            )
        ),
        ToolDefinition(
            id = "card_lab",
            indexNum = "08",
            kanji = "札",
            division = Division.VISUAL,
            title = "CARD LAB",
            specTag = "CARBON · BRAT",
            icon = Icons.Outlined.Image,
            outputKind = OutputKind.IMAGE,
            variants = listOf(
                EngineVariant("carbon", "Carbon Code", "/imagecreator/carbon-v1", mapOf("text" to "code"), directMedia = "image"),
                EngineVariant("brat1", "Brat V1", "/imagecreator/brat-v1", mapOf("text" to "text"), directMedia = "image"),
                EngineVariant("iphone", "iPhone Msg", "/imagecreator/iphone-message", mapOf("text" to "text"), directMedia = "image"),
                EngineVariant("note", "Notebook", "/imagecreator/notebook-handwriting", mapOf("text" to "text"), directMedia = "image"),
                EngineVariant("win", "Win Dialog", "/imagecreator/message-box", mapOf("text" to "text"), directMedia = "image")
            ),
            inputs = listOf(
                InputSpec(
                    "text",
                    "CARD CONTENT",
                    "Code or text...",
                    multiline = true,
                    defaultValue = "val gang = \"Tokyo Manji\"\nprintln(gang)"
                )
            ),
            presets = listOf(
                QuickPreset("Kotlin Card", mapOf("text" to "val gang = \"Tokyo Manji\"\nprintln(gang)")),
                QuickPreset("Brat", mapOf("text" to "relentless era"))
            )
        ),
        ToolDefinition(
            id = "qr_web",
            indexNum = "09",
            kanji = "印",
            division = Division.VISUAL,
            title = "QR & WEB",
            specTag = "QR · WEBSS",
            icon = Icons.Outlined.QrCode2,
            outputKind = OutputKind.IMAGE,
            variants = listOf(
                EngineVariant("qr1", "QR V1", "/imagecreator/qr-v1", mapOf("target" to "text"), directMedia = "image"),
                EngineVariant("qr2", "QR V2", "/imagecreator/qr-v2", mapOf("target" to "text"), directMedia = "image"),
                EngineVariant("webss", "WebShot", "/ssweb/webss", mapOf("target" to "url"), directMedia = "image")
            ),
            inputs = listOf(
                InputSpec("target", "URL / DATA", "https://docs.prexzyapis.com", defaultValue = "https://docs.prexzyapis.com")
            ),
            presets = listOf(
                QuickPreset("Prexzy Docs", mapOf("target" to "https://docs.prexzyapis.com")),
                QuickPreset("GitHub", mapOf("target" to "https://github.com"))
            )
        ),
        ToolDefinition(
            id = "emoji_mix",
            indexNum = "10",
            kanji = "合",
            division = Division.VISUAL,
            title = "EMOJI MIX",
            specTag = "FUSION PNG",
            icon = Icons.Outlined.Extension,
            outputKind = OutputKind.EMOJI_FUSION,
            variants = listOf(
                EngineVariant("kitchen", "Kitchen", "/search/emoji-kitchen", mapOf("left" to "emoji", "right" to "target"))
            ),
            inputs = listOf(
                InputSpec("left", "EMOJI A", "🔥", defaultValue = "🔥"),
                InputSpec("right", "EMOJI B", "🐉", defaultValue = "🐉")
            ),
            presets = listOf(
                QuickPreset("Dragon Fire", mapOf("left" to "🔥", "right" to "🐉")),
                QuickPreset("Crown Tear", mapOf("left" to "😭", "right" to "👑")),
                QuickPreset("Twin Devils", mapOf("left" to "😡", "right" to "😇"))
            )
        ),

        // ==================== 04 CODE ====================
        ToolDefinition(
            id = "compiler",
            indexNum = "11",
            kanji = "機",
            division = Division.CODE,
            title = "COMPILER",
            specTag = "6 LANGS",
            icon = Icons.Outlined.Terminal,
            outputKind = OutputKind.TERMINAL,
            variants = listOf(
                EngineVariant("js", "JS", "/tools/compilejs", mapOf("code" to "code")),
                EngineVariant("py", "Python", "/tools/compilepython", mapOf("code" to "code")),
                EngineVariant("cpp", "C++", "/tools/compilecpp", mapOf("code" to "code")),
                EngineVariant("c", "C", "/tools/compilec", mapOf("code" to "code")),
                EngineVariant("java", "Java", "/tools/compilejava", mapOf("code" to "code")),
                EngineVariant("cs", "C#", "/tools/compilecsharp", mapOf("code" to "code"))
            ),
            inputs = listOf(
                InputSpec(
                    "code",
                    "CODE",
                    "Source code...",
                    multiline = true,
                    defaultValue = "const units = ['Div-1', 'Div-2', 'Div-3'];\nconsole.log(units.join(' // '));"
                )
            ),
            presets = listOf(
                QuickPreset("JS Sample", mapOf("code" to "const units = ['Div-1', 'Div-2', 'Div-3'];\nconsole.log(units.join(' // '));")),
                QuickPreset("Py Sample", mapOf("code" to "for y in [2005, 2017]:\n    print(f'Timeline: {y}')"))
            )
        ),
        ToolDefinition(
            id = "obfuscator",
            indexNum = "12",
            kanji = "盾",
            division = Division.CODE,
            title = "OBFUSCATE",
            specTag = "JS · HTML",
            icon = Icons.Outlined.Security,
            outputKind = OutputKind.TERMINAL,
            variants = listOf(
                EngineVariant("med", "JS Med", "/tools/obfmedium", mapOf("code" to "code")),
                EngineVariant("high", "JS High", "/tools/obfhigh", mapOf("code" to "code")),
                EngineVariant("ext", "JS Max", "/tools/obfextreme", mapOf("code" to "code")),
                EngineVariant("html", "HTML Vault", "/tools/htmlhigh", mapOf("code" to "html"))
            ),
            inputs = listOf(
                InputSpec(
                    "code",
                    "RAW SCRIPT",
                    "Code to lock...",
                    multiline = true,
                    defaultValue = "function verify(key) { return key === 'TOMAN_05'; }"
                )
            ),
            presets = listOf(
                QuickPreset("Auth Fn", mapOf("code" to "function verify(key) { return key === 'TOMAN_05'; }"))
            )
        ),
        ToolDefinition(
            id = "font_styler",
            indexNum = "13",
            kanji = "字",
            division = Division.CODE,
            title = "35 FONTS",
            specTag = "UNICODE",
            icon = Icons.Outlined.TextFields,
            outputKind = OutputKind.FONT_WALL,
            variants = listOf(
                EngineVariant("all", "All 35+", "/tools/allstyles", mapOf("text" to "text"))
            ),
            inputs = listOf(
                InputSpec("text", "INPUT WORD", "Tokyo Revengers", defaultValue = "Tokyo Revengers")
            ),
            presets = listOf(
                QuickPreset("Tokyo Revengers", mapOf("text" to "Tokyo Revengers")),
                QuickPreset("Multi Tools", mapOf("text" to "Multi Tools")),
                QuickPreset("Manjiro", mapOf("text" to "Manjiro"))
            )
        ),
        ToolDefinition(
            id = "translator",
            indexNum = "14",
            kanji = "訳",
            division = Division.CODE,
            title = "TRANSLATE",
            specTag = "JP · EN · ID",
            icon = Icons.Outlined.Translate,
            outputKind = OutputKind.TRANSLATION,
            variants = listOf(
                EngineVariant("japid", "JP -> ID", "/tools/jatoid", mapOf("text" to "text")),
                EngineVariant("enid", "EN -> ID", "/tools/entoid", mapOf("text" to "text")),
                EngineVariant("iden", "ID -> EN", "/tools/idtoen", mapOf("text" to "text")),
                EngineVariant("krid", "KR -> ID", "/tools/kotoid", mapOf("text" to "text")),
                EngineVariant("zhid", "ZH -> ID", "/tools/zhtoid", mapOf("text" to "text")),
                EngineVariant("detect", "Detect", "/tools/detectlanguage", mapOf("text" to "text"))
            ),
            inputs = listOf(
                InputSpec(
                    "text",
                    "SOURCE TEXT",
                    "Teks...",
                    multiline = true,
                    defaultValue = "新しい時代を創る。"
                )
            ),
            presets = listOf(
                QuickPreset("JP Quote", mapOf("text" to "新しい時代を創る。")),
                QuickPreset("EN Quote", mapOf("text" to "Stand firm against every storm."))
            )
        ),
        ToolDefinition(
            id = "short_url",
            indexNum = "15",
            kanji = "網",
            division = Division.CODE,
            title = "NET LINK",
            specTag = "SHORT · DNS",
            icon = Icons.Outlined.Link,
            outputKind = OutputKind.SHORTENER,
            variants = listOf(
                EngineVariant("spoo", "Spoo.me", "/tools/spooMe", mapOf("target" to "url")),
                EngineVariant("tinu", "tinu.be", "/tools/tinube", mapOf("target" to "url")),
                EngineVariant("dns", "HostCheck", "/tools/hostchecksimple", mapOf("target" to "domain")),
                EngineVariant("yt_txt", "YT Transcript", "/tools/youtube-transcript", mapOf("target" to "url"))
            ),
            inputs = listOf(
                InputSpec("target", "URL OR DOMAIN", "https://docs.prexzyapis.com", defaultValue = "https://docs.prexzyapis.com")
            ),
            presets = listOf(
                QuickPreset("Prexzy URL", mapOf("target" to "https://docs.prexzyapis.com")),
                QuickPreset("github.com", mapOf("target" to "github.com"))
            )
        ),

        // ==================== 05 RECON ====================
        ToolDefinition(
            id = "stalker",
            indexNum = "16",
            kanji = "諜",
            division = Division.RECON,
            title = "STALKER",
            specTag = "GH · TT · IG",
            icon = Icons.Outlined.PersonSearch,
            outputKind = OutputKind.STALKER,
            variants = listOf(
                EngineVariant("github", "GitHub", "/stalk/github", mapOf("user" to "username")),
                EngineVariant("tiktok", "TikTok", "/stalk/tiktok", mapOf("user" to "username")),
                EngineVariant("yt", "YouTube", "/stalk/ytstalk", mapOf("user" to "user")),
                EngineVariant("ig", "Instagram", "/stalk/igstalkV2", mapOf("user" to "user"))
            ),
            inputs = listOf(
                InputSpec("user", "USERNAME", "torvalds", defaultValue = "torvalds")
            ),
            presets = listOf(
                QuickPreset("torvalds", mapOf("user" to "torvalds")),
                QuickPreset("khaby.lame", mapOf("user" to "khaby.lame"))
            )
        ),
        ToolDefinition(
            id = "manga_hub",
            indexNum = "17",
            kanji = "漫",
            division = Division.RECON,
            title = "MANGA & YT",
            specTag = "KOMIKU · LIRIK",
            icon = Icons.Outlined.MenuBook,
            outputKind = OutputKind.MANGA_LIST,
            variants = listOf(
                EngineVariant("manga", "Komiku", "/anime/manga-search", mapOf("q" to "query")),
                EngineVariant("yt", "YT Search", "/search/youtube", mapOf("q" to "q")),
                EngineVariant("lyrics", "Lyrics", "/search/lyrics", mapOf("q" to "title")),
                EngineVariant("gplay", "PlayStore", "/apps/gplay-search", mapOf("q" to "query"))
            ),
            inputs = listOf(
                InputSpec("q", "SEARCH QUERY", "Tokyo Revengers", defaultValue = "Tokyo Revengers")
            ),
            presets = listOf(
                QuickPreset("Tokyo Revengers", mapOf("q" to "Tokyo Revengers")),
                QuickPreset("Cry Baby", mapOf("q" to "Cry Baby"))
            )
        ),
        ToolDefinition(
            id = "weather_live",
            indexNum = "18",
            kanji = "気",
            division = Division.RECON,
            title = "RADAR LIVE",
            specTag = "CUACA · BOLA",
            icon = Icons.Outlined.Cloud,
            outputKind = OutputKind.WEATHER_SPORTS,
            variants = listOf(
                EngineVariant("cuaca", "Weather", "/search/cuaca", mapOf("kota" to "kota")),
                EngineVariant("bola", "Live Scores", "/sports/goallivescore"),
                EngineVariant("games", "Free Games", "/search/freetogame")
            ),
            inputs = listOf(
                InputSpec("kota", "CITY (WEATHER)", "Bandar Lampung", defaultValue = "Bandar Lampung")
            ),
            presets = listOf(
                QuickPreset("Bandar Lampung", mapOf("kota" to "Bandar Lampung")),
                QuickPreset("Tokyo", mapOf("kota" to "Tokyo")),
                QuickPreset("Jakarta", mapOf("kota" to "Jakarta"))
            )
        )
    )

    val rawSamples: List<RawEndpointSample> = listOf(
        RawEndpointSample("AI", "Gemini", "/ai/gemini", mapOf("prompt" to "Halo Shibuya")),
        RawEndpointSample("AI", "DeepSeek V4", "/ai/deepseek-v4-flash", mapOf("text" to "Explain Kotlin Flow")),
        RawEndpointSample("AI", "ZImage", "/ai/zimage", mapOf("prompt" to "tokyo midnight motorcycle anime")),
        RawEndpointSample("TOOLS", "35+ Styles", "/tools/allstyles", mapOf("text" to "Toman")),
        RawEndpointSample("TOOLS", "JS Run", "/tools/compilejs", mapOf("code" to "console.log(2005)")),
        RawEndpointSample("TOOLS", "Spoo Short", "/tools/spooMe", mapOf("url" to "https://docs.prexzyapis.com")),
        RawEndpointSample("RECON", "GitHub", "/stalk/github", mapOf("username" to "torvalds")),
        RawEndpointSample("SEARCH", "Cuaca", "/search/cuaca", mapOf("kota" to "Bandar Lampung")),
        RawEndpointSample("ANIME", "Komiku", "/anime/manga-search", mapOf("query" to "Tokyo Revengers")),
        RawEndpointSample("SPORTS", "Live Bola", "/sports/goallivescore", emptyMap())
    )
}
