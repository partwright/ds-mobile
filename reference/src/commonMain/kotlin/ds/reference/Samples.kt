package ds.reference

/** One piece of sample text in the three lengths every specimen shows. */
class Sample(val short: String, val expected: String, val long: String) {
    val all: List<String> get() = listOf(short, expected, long)
}

/** The reference's copy, in one place: dry, and long where real data gets long. */
object Samples {
    val title = Sample(
        "Hi",
        "Settings",
        "Settings for the settings you set before you knew what any of them did",
    )
    val label = Sample("PIN", "Display name", "Name you would like strangers to mispronounce on the phone")
    val hint = Sample(
        "Required.",
        "Shown to the people you call.",
        "Shown to the people you call, the people they forward you to, and, through no fault of ours, " +
            "a regional sales office in a time zone you did not know existed.",
    )
    val about = Sample("Saves space.", "Stores equal files once.", "Stores equal files once, and files that are merely similar with visible reluctance.")
    val explained = Sample(
        "Equal files, once.",
        "Files are cut into blocks and each block is kept once. Backups get smaller and take longer.",
        "Files are cut into blocks and each block is kept once. Backups get smaller and take longer, " +
            "which is the whole trade, though the first run takes longest of all, because it has to read " +
            "everything you own, including the forty-one copies of the same holiday photo you were sure " +
            "you had deleted. You had not. Nobody ever has.",
    )
    val tag = Sample("Ok", "Failed", "Failed, and it would rather not talk about whose fault that was")
    val placeholder = Sample("Name", "Something sensible, for once", "Anything at all, as long as it is not password123 again, we have talked about this")
    val value = Sample(
        "Bo",
        "Margaret Holloway",
        "https://lamps.example/kitchen/0f3a9c2e7b1d4e6f8a5c3b2d1e0f9a8b7c6d5e4f3a2b1c0d?utm_source=regret",
    )
    val error = Sample(
        "Too short.",
        "That is not a name, that is a keyboard falling over.",
        "The server read this, thought about it for eleven seconds, and declined on principle. " +
            "It has not said which principle.",
    )
    val area = Sample(
        "Milk.",
        "Milk\nEggs\nSomething green, to feel better about the eggs",
        "Monday: call the landlord about the lamp.\nTuesday: call the landlord about the landlord.\n" +
            "Wednesday: https://lamps.example/support/ticket/000000000000000000000000000000000000000417",
    )
    val tabs = listOf(
        listOf("A", "B", "C"),
        listOf("General", "Privacy", "About"),
        listOf("Things you will regret", "Things you already regret", "Legal"),
    )
    val cells = listOf(
        listOf("S", "M", "L"),
        listOf("Light", "Dark", "System"),
        listOf("Only on Tuesdays", "Whenever the moon agrees", "Never, obviously"),
    )
    val months = listOf("January", "February", "March", "April", "Smarch", "The long one after August, the one with all the forms")
    val check = Sample("Wi-Fi", "Start with the system", "Remind me to drink water, and then, when I ignore that, remind me again, louder")
    val button = Sample("Ok", "Install", "Install everything, ask nothing, regret later")
    val settled = Sample("Done", "Installed", "Installed, configured, and already quietly judging your other apps")
    val action = Sample("Sync", "Install tools", "Install the tools that install the tools that the first tools forgot")
    val why = Sample("Once.", "Needed once, about 40 MB.", "Needed once, about 40 MB, which is roughly the size of the apology email we will send if it fails.")
    val row = Sample("Keys", "Agent tools", "Everything the agent may touch while you are asleep, and the reasons it gave")
    val unit = Sample("5 s", "2000 lines", "a hundred thousand lines")
    val place = Sample("Tools", "Settings › Appearance", "Settings › Agents › Things agents do › Things agents did › Things nobody asked about")
    val none = "Nothing by that name."
    val step = Sample("2/3", "2 of 3", "Step 2 of 3, or so the manual claims, and the manual has been wrong before")
}
