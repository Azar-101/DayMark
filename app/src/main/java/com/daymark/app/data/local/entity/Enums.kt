package com.daymark.app.data.local.entity

/**
 * Lifecycle state of a single day's task instance in `daily_tasks`.
 *
 * - [PENDING]: Not yet completed; counts in the daily score denominator (unless bonus).
 * - [DONE]: Completed; adds its weight to the numerator (and denominator unless bonus).
 * - [SKIPPED_EXCUSED]: Excused for today; excluded from the denominator so sick/rest days
 *   do not unfairly penalize the user's daily or monthly mark.
 */
enum class TaskStatus {
    PENDING,
    DONE,
    SKIPPED_EXCUSED
}

/**
 * Tracking strategy for yearly resolutions.
 */
enum class ResolutionType {
    /** Auto-computed via SQL COUNT(*) of DONE rows in `daily_tasks` for the resolution year. */
    LINKED_HABIT,

    /** Manual integer counter (e.g., "Read 12 books") incremented with a quick +1 button. */
    COUNT,

    /** Checklist-style big goal backed by `resolution_milestones`. */
    MILESTONE
}
