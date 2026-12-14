import com.whiskersapps.lib.Sniffer
import lib.*
import java.io.File

enum class SkinTone(val value: String) {
    Default("default"),
    Light("light"),
    MediumLight("medium_light"),
    Medium("medium"),
    MediumDark("medium_dark"),
    Dark("dark"),
}

data class Emoji(
    val emoji: String,
    val skinTone: SkinTone,
    val name: String,
    val tags: String
)

suspend fun main() {
    val pluginHandler = PluginHandler("emojis")
    val emojisCsvPath = File(getJarPath(), "emojis.csv")
    val historyPath = File(System.getenv("XDG_CONFIG_HOME") ?: "${System.getProperty("user.home")}/.config/", "mordomo_emojis_history.json")

    val emojis = emojisCsvPath.readLines().drop(1).map { line ->
        val sections = line.split(",")
        val emoji = sections[0]
        var name = sections[1]
        val tags = sections[2]

        val skinTone = if(name.endsWith(" light skin tone"))
            SkinTone.Light
        else if(name.endsWith("medium-light skin tone"))
            SkinTone.MediumLight
        else if(name.endsWith("medium skin tone"))
            SkinTone.Medium
        else if(name.endsWith("medium-dark skin tone"))
            SkinTone.MediumDark
        else if(name.endsWith(" dark skin tone"))
            SkinTone.Dark
        else
            SkinTone.Default

        name = name.replace(" light skin tone", "")
            .replace("medium-light skin tone", "")
            .replace("medium skin tone", "")
            .replace("medium-dark skin tone", "")
            .replace(" dark skin tone", "")
            .replace(Regex("(^|\\s)\\p{L}")) { it.value.uppercase() } // Uppercase Name


        Emoji(emoji, skinTone,  name, tags)
    }

    val sniffer = Sniffer()

    pluginHandler.listen { message, pluginSettings, _ ->
        when (message) {
            is GetEntries -> {
                val searchText = message.searchText
                val skinTone = pluginSettings["skin_color"]

                if(searchText.isBlank()){
                    pluginHandler.sendEntries(emptyList())
                    return@listen
                }

                val entries = emojis
                    .filter { emoji -> emoji.skinTone.value == skinTone }
                    .filter { emoji ->
                        sniffer.matches(emoji.name, searchText) || sniffer.matches(emoji.tags, searchText)
                    }.map { emoji ->
                        Entry(
                            title = "${emoji.emoji} ${emoji.name}",
                            action = CopyText(textCopy = emoji.emoji)
                        )
                    }

                pluginHandler.sendEntries(entries)
            }

            else -> {}
        }
    }
}
