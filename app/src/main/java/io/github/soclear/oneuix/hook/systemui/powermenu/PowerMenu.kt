package io.github.soclear.oneuix.hook.systemui.powermenu

import android.app.AndroidAppHelper
import android.content.Context
import com.samsung.android.globalactions.presentation.SamsungGlobalActions
import com.samsung.android.globalactions.presentation.SamsungGlobalActionsPresenter
import com.samsung.android.globalactions.presentation.viewmodel.ActionViewModel
import com.samsung.android.globalactions.presentation.viewmodel.ViewType
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import io.github.soclear.oneuix.BuildConfig
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.data.Package
import io.github.soclear.oneuix.data.PowerMenuAction

object PowerMenu {
    private var installed = false
    private val centerViewTypes = listOf(
        ViewType.CENTER_ICON_1P_VIEW,
        ViewType.CENTER_ICON_2P_VIEW,
        ViewType.CENTER_ICON_3P_VIEW,
        ViewType.CENTER_ICON_4P_VIEW,
        ViewType.CENTER_ICON_5P_VIEW,
        ViewType.CENTER_ICON_6P_VIEW,
        ViewType.CENTER_ICON_7P_VIEW,
        ViewType.CENTER_ICON_8P_VIEW,
    )

    private fun systemAction(actionName: String): (SamsungGlobalActions) -> ActionViewModel = { globalActions ->
        val viewModelFactory = XposedHelpers.getObjectField(globalActions, "mViewModelFactory")
        XposedHelpers.callMethod(
            viewModelFactory,
            "createActionViewModel",
            globalActions,
            actionName
        ) as ActionViewModel
    }

    fun hookPowerMenuActions(
        loadPackageParam: LoadPackageParam,
        configuredActions: List<PowerMenuAction>,
    ) {
        if (loadPackageParam.processName != Package.SYSTEMUI || installed) {
            return
        }
        val callback = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val presenter = param.thisObject as? SamsungGlobalActionsPresenter ?: return
                val normalizedActions = PowerMenuAction.normalize(configuredActions)
                val visibleActions = normalizedActions.filter { it.visible }

                PowerMenuAction.DEFAULT_ORDER.forEach(presenter::clearActions)

                visibleActions.forEachIndexed { index, action ->
                    runCatching {
                        presenter.addAction(createAction(presenter, action.name, index))
                    }.onFailure {
                        XposedBridge.log(it)
                    }
                }
            }
        }

        try {
            XposedHelpers.findAndHookMethod(
                "com.samsung.android.globalactions.presentation.SamsungGlobalActionsPresenter",
                loadPackageParam.classLoader,
                "createActions",
                callback
            )
            installed = true
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    private fun createAction(
        globalActions: SamsungGlobalActions,
        actionName: String,
        index: Int,
    ): ActionViewModel {
        val action = when (actionName) {
            PowerMenuAction.RESTART_SYSTEMUI -> RestartSystemUIActionViewModel(globalActions)
            PowerMenuAction.RESTART_RECOVERY -> RestartRecoveryActionViewModel(globalActions)
            PowerMenuAction.RESTART_DOWNLOAD -> RestartDownloadActionViewModel(globalActions)
            else -> systemAction(actionName)(globalActions)
        }

        val actionInfo = action.actionInfo

        // Force localization for the restart message if it's English or missing
        if (actionName == PowerMenuAction.FORCE_RESTART_MESSAGE) {
            runCatching {
                val context = AndroidAppHelper.currentApplication()
                val moduleContext = context.createPackageContext(BuildConfig.APPLICATION_ID, Context.CONTEXT_IGNORE_SECURITY)
                val localizedMessage = moduleContext.getString(R.string.forceRestartMessage_content)
                actionInfo.label = localizedMessage
            }
        }

        actionInfo.viewType = when (actionName) {
            PowerMenuAction.FORCE_RESTART_MESSAGE -> ViewType.BOTTOM_FORCE_RESTART_MSG_VIEW
            PowerMenuAction.SIDE_KEY_SETTINGS -> ViewType.KEY_SETTINGS_VIEW
            else -> centerViewTypes.getOrElse(index) { ViewType.CENTER_ICON_CUSTOM_VIEW }
        }

        return action
    }
}
