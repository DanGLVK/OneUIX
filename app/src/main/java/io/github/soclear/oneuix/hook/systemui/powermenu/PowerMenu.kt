package io.github.soclear.oneuix.hook.systemui.powermenu

import android.app.AndroidAppHelper
import android.content.Context
import com.samsung.android.globalactions.presentation.SamsungGlobalActions
import com.samsung.android.globalactions.presentation.viewmodel.ActionViewModel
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
                val presenter = param.thisObject
                val classLoader = loadPackageParam.classLoader

                val normalizedActions = PowerMenuAction.normalize(configuredActions)
                val visibleActions = normalizedActions.filter { it.visible }

                PowerMenuAction.DEFAULT_ORDER.forEach { name ->
                    XposedHelpers.callMethod(presenter, "clearActions", name)
                }

                var iconIndex = 0
                visibleActions.forEach { action ->
                    runCatching {
                        val isSpecial = action.name == PowerMenuAction.FORCE_RESTART_MESSAGE || action.name == PowerMenuAction.SIDE_KEY_SETTINGS
                        val actionViewModel = createAction(presenter as SamsungGlobalActions, action.name, if (isSpecial) -1 else iconIndex, classLoader)
                        XposedHelpers.callMethod(presenter, "addAction", actionViewModel)
                        if (!isSpecial) iconIndex++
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
        classLoader: ClassLoader,
    ): ActionViewModel {
        val systemRestartIconId = runCatching {
            val restartAction = systemAction(PowerMenuAction.RESTART)(globalActions)
            val info = restartAction.actionInfo
            info.icon
        }.getOrDefault(-1)

        val action = when (actionName) {
            PowerMenuAction.RESTART_SYSTEMUI -> RestartSystemUIActionViewModel(globalActions, systemRestartIconId)
            PowerMenuAction.RESTART_RECOVERY -> RestartRecoveryActionViewModel(globalActions, systemRestartIconId)
            PowerMenuAction.RESTART_DOWNLOAD -> RestartDownloadActionViewModel(globalActions, systemRestartIconId)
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

        val viewTypeEnumClass = XposedHelpers.findClass("com.samsung.android.globalactions.presentation.viewmodel.ViewType", classLoader)

        val viewTypeName = when (actionName) {
            PowerMenuAction.FORCE_RESTART_MESSAGE -> "BOTTOM_FORCE_RESTART_MSG_VIEW"
            PowerMenuAction.SIDE_KEY_SETTINGS -> "KEY_SETTINGS_VIEW"
            else -> {
                val types = listOf(
                    "CENTER_ICON_1P_VIEW",
                    "CENTER_ICON_2P_VIEW",
                    "CENTER_ICON_3P_VIEW",
                    "CENTER_ICON_4P_VIEW",
                    "CENTER_ICON_5P_VIEW",
                    "CENTER_ICON_6P_VIEW",
                    "CENTER_ICON_7P_VIEW",
                    "CENTER_ICON_8P_VIEW"
                )
                types.getOrElse(index) { "CENTER_ICON_CUSTOM_VIEW" }
            }
        }

        val viewType = XposedHelpers.getStaticObjectField(viewTypeEnumClass, viewTypeName)
        XposedHelpers.callMethod(actionInfo, "setViewType", viewType)
        return action
    }
}
