package com.virtus.remens.widget

import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.virtus.remens.R
import com.virtus.remens.data.DoseStatus
import com.virtus.remens.data.Goal
import com.virtus.remens.data.Repo
import com.virtus.remens.domain.CycleEngine
import com.virtus.remens.domain.MedEngine
import com.virtus.remens.ui.MainActivity

class RemensWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) = updateAll(ctx)

    companion object {
        fun updateAll(ctx: Context) {
            runCatching { SmallWidgets.update(ctx) }
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, RemensWidget::class.java))
            if (ids.isEmpty()) return
            val d = Repo.data.value
            val v = RemoteViews(ctx.packageName, R.layout.widget_remens)
            v.setTextViewText(R.id.w_title, com.virtus.remens.data.L.brand)
            if (!d.settings.onboarded || d.settings.pinHash.isNotEmpty() && d.settings.discreet) {
                v.setTextViewText(R.id.w_main, if (d.settings.onboarded) t("Gizli") else t("Kurulumu tamamla"))
                v.setTextViewText(R.id.w_phase, "")
                v.setTextViewText(R.id.w_meds, "")
            } else {
                val info = CycleEngine.analyze(d)
                val main = when {
                    !d.settings.cycleOn -> MedEngine.plan(d, info, info.today).let { p -> if (p.isEmpty()) t("Sağlıklı günler") else tf("İlaç: {0} / {1}", p.count { it.event?.status == DoseStatus.TAKEN }, p.size) }
                    d.settings.goal == Goal.PREGNANT -> CycleEngine.pregnancyWeek(d)?.let { tf("{0}. hafta", it.first) } ?: t("Gebelik")
                    !info.hasData -> t("Veri yok")
                    info.inPeriod -> tf("Regl {0}. gün", info.periodDay)
                    info.lateDays > 0 -> tf("{0} gün gecikme", info.lateDays)
                    else -> tf("Regle {0} gün", info.daysUntil)
                }
                v.setTextViewText(R.id.w_main, main)
                v.setTextViewText(R.id.w_phase, if (info.hasData && d.settings.cycleOn) tf("{0} · {1}. gün", info.phase.label, info.cycleDay) else "")
                val plan = MedEngine.plan(d, info, info.today)
                val taken = plan.count { it.event?.status == DoseStatus.TAKEN }
                v.setTextViewText(R.id.w_meds, if (plan.isEmpty()) "" else tf("İlaç: {0} / {1}", taken, plan.size))
            }
            val pi = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(ids, v)
        }
    }
}
