package com.tide

/** Intent actions that MainActivity understands. Used by widgets, the tile, shortcuts and notifications. */
object IntentActions {
    /** Open the Add expense sheet. Optional extra [EXTRA_CATEGORY] pre-selects a category. */
    const val ADD_EXPENSE = "com.tide.action.ADD_EXPENSE"
    /** Open Activity on the "Needs tagging" filter. */
    const val REVIEW = "com.tide.action.REVIEW"
    /** Open Budgets. */
    const val BUDGETS = "com.tide.action.BUDGETS"
    /** Open a specific transaction. Extra [EXTRA_TXN_ID] (Long). */
    const val OPEN_TXN = "com.tide.action.OPEN_TXN"

    const val EXTRA_CATEGORY = "category"
    const val EXTRA_TXN_ID = "txn_id"
}
