package com.santiifm.milou.data.model

import com.santiifm.milou.R

enum class DownloadStatus {
    PREPARING,
    DOWNLOADING,
    COPYING,
    UNZIPPING,
    COMPLETED,
    FAILED,
    STOPPED
}

data class StatusAssets(
    val currentStatusIcon: Int,
    val availableStatusIcons: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as StatusAssets
        return currentStatusIcon == other.currentStatusIcon &&
            availableStatusIcons.contentEquals(other.availableStatusIcons)
    }

    override fun hashCode(): Int =
        31 * currentStatusIcon + availableStatusIcons.contentHashCode()
}

data class DownloadItemModel(
    val name: String,
    val fileName: String,
    val downloadSpeed: Float,
    val progress: Float,
    val fileSize: Long,
    val downloadedBytes: Long = 0L,
    val status: DownloadStatus,
    val statusMessage: String? = null
)

fun DownloadItemModel.getStatusAssets(): StatusAssets = when (status) {
    DownloadStatus.PREPARING -> StatusAssets(R.drawable.ic_arrow_down, intArrayOf())
    DownloadStatus.DOWNLOADING -> StatusAssets(R.drawable.ic_arrow_down, intArrayOf(R.drawable.ic_stop))
    DownloadStatus.COPYING -> StatusAssets(R.drawable.ic_folder, intArrayOf())
    DownloadStatus.UNZIPPING -> StatusAssets(R.drawable.ic_extract, intArrayOf(R.drawable.ic_stop))
    DownloadStatus.COMPLETED -> StatusAssets(R.drawable.ic_arrow_up, intArrayOf(R.drawable.ic_retry, R.drawable.ic_trash))
    DownloadStatus.FAILED -> StatusAssets(
        R.drawable.ic_error,
        if (statusMessage != null) intArrayOf(R.drawable.ic_trash)
        else intArrayOf(R.drawable.ic_retry, R.drawable.ic_trash)
    )
    DownloadStatus.STOPPED -> StatusAssets(R.drawable.ic_stop, intArrayOf(R.drawable.ic_retry, R.drawable.ic_trash))
}