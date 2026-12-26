package ds.theme

/**
 * The app's own `track(event, properties)`, where every widget under a [DsTheme] reports what was
 * done, before it calls the app back. The event is the name the app gave that widget: a constant,
 * never a label or anything read from data.
 *
 * Privacy, the hard rule: no property carries what a person typed, how long it was, or an option's
 * label or value. The keys and values are [Tracked]'s and an option's index, nothing else.
 */
typealias Track = (event: String, properties: Map<String, String>) -> Unit

/** The property keys a widget reports, and the values that are fixed; a flag is "true" or "false". */
object Tracked {
    /** Button, IconButton: "false" is a tap on a button that is off, answered with why. */
    const val ENABLED = "enabled"

    /** KeyButton: whether a hold fired it, by its own action or by the first of its repeats. */
    const val HELD = "held"

    /** CheckRow: the state the tap asks for. */
    const val CHECKED = "checked"

    /** Fold: the state the tap asks for. */
    const val OPEN = "open"

    /** Select, Tabs, SearchHits: the picked option's place in the list, from 0. */
    const val INDEX = "index"

    /** Reorder, Swap: a moved thing's place before and after, from 0; a Swap leaves out the one it has not. */
    const val FROM = "from"
    const val TO = "to"

    /** Stepper: [UP] or [DOWN], never the value. */
    const val DIRECTION = "direction"
    const val UP = "up"
    const val DOWN = "down"

    /** TopBar, Screen: what went back, the [ARROW] or the [SYSTEM]'s gesture or key. */
    const val BY = "by"
    const val ARROW = "arrow"
    const val SYSTEM = "system"

    /** Ends the event of a CheckRow's (?): opening it is not a toggle, so it does not count as one. */
    const val HINT = "_hint"

    /** Ends the event of a FloatingWindow's cross. */
    const val CLOSE = "_close"
}
