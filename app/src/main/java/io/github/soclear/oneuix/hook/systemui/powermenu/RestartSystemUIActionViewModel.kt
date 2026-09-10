package io.github.soclear.oneuix.hook.systemui.powermenu

import android.app.AndroidAppHelper
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.Process
import de.robv.android.xposed.XposedHelpers
import com.samsung.android.globalactions.presentation.viewmodel.ActionInfo
import com.samsung.android.globalactions.presentation.viewmodel.ActionViewModel
import io.github.soclear.oneuix.BuildConfig
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.data.PowerMenuAction

class RestartSystemUIActionViewModel(
    private val globalActions: Any,
    private val systemIconId: Int,
) : ActionViewModel {
    private val actionInfo = ActionInfo().apply {
        val context = AndroidAppHelper.currentApplication()
        val moduleContext = context.createPackageContext(BuildConfig.APPLICATION_ID, Context.CONTEXT_IGNORE_SECURITY)
        name = PowerMenuAction.RESTART_SYSTEMUI
        label = moduleContext.getString(R.string.restartSystemUI)
        if (systemIconId != -1) {
            icon = systemIconId
        }
    }

    override fun getActionInfo(): ActionInfo = actionInfo

    override fun onPress() {
        val isActionConfirming = XposedHelpers.callMethod(globalActions, "isActionConfirming") as Boolean
        if (!isActionConfirming) {
            XposedHelpers.callMethod(globalActions, "confirmAction", this)
            return
        }

        XposedHelpers.callMethod(globalActions, "dismissDialog", false)

        Handler(Looper.getMainLooper()).postDelayed({
            Process.killProcess(Process.myPid())
        }, 100L)
    }

    override fun setActionInfo(actionInfo: ActionInfo) {}
}
