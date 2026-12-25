package com.nnk.appkira.domain.model

enum class AppSortOrder {
    NAME,
    STOP_STATUS,
    LAST_USED,
    APP_TYPE,
    ;

    val comparator: Comparator<AppInformationModel>
        get() =
            when (this) {
                NAME -> byName

                STOP_STATUS -> compareBy<AppInformationModel> { it.stopStatus }.then(byName)

                // Least recently used first: these are the best candidates to stop
                LAST_USED -> compareBy<AppInformationModel> { it.lastTimeUsed }.then(byName)

                APP_TYPE -> compareBy<AppInformationModel> { it.isSystemApp }.then(byName)
            }

    companion object {
        // Apps without a real label are listed last
        private val byName =
            compareBy<AppInformationModel>(
                { it.name == it.packageName },
                { it.name.lowercase() },
            )

        fun getByName(name: String?): AppSortOrder = entries.find { it.name == name } ?: NAME
    }
}
