package com.virtus.remens.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.virtus.remens.R
import com.virtus.remens.data.Goal
import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import com.virtus.remens.data.Repo
import com.virtus.remens.domain.CycleEngine
import com.virtus.remens.domain.MedEngine
import com.virtus.remens.notify.Notifier
import java.time.LocalTime

/** Küçük (2x1) widget: sıradaki ilaç dozu. */
class DoseWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) = SmallWidgets.update(ctx)
}

/** Küçük (2x1) widget: döngü günü / gebelik haftası / menopoz. */
class CycleWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) = SmallWidgets.update(ctx)
}

object SmallWidgets {
    private fun hidden(): Boolean { val s = Repo.data.value.settings; return !s.onboarded || (s.pinHash.isNotEmpty() && s.discreet) }

    fun update(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val d = Repo.data.value
        val info = CycleEngine.analyze(d)
        mgr.getAppWidgetIds(ComponentName(ctx, DoseWidget::class.java)).takeIf { it.isNotEmpty() }?.let { ids ->
            val v = RemoteViews(ctx.packageName, R.layout.widget_small)
            v.setInt(R.id.ws_root, "setBackgroundResource", R.drawable.widget_bg_dose)
            v.setTextViewText(R.id.ws_label, "💊 " + t("Sıradaki doz"))
            if (hidden()) { v.setTextViewText(R.id.ws_main, t("Gizli")); v.setTextViewText(R.id.ws_sub, "") }
            else {
                val plan = MedEngine.plan(d, info, info.today)
                val now = LocalTime.now()
                val next = plan.filter { it.event == null }.sortedBy { it.time ?: LocalTime.MAX }.let { p -> p.firstOrNull { (it.time ?: LocalTime.MAX) >= now.minusMinutes(60) } ?: p.firstOrNull() }
                if (next == null) {
                    v.setTextViewText(R.id.ws_main, if (plan.isEmpty()) t("Bugün yok") else "✓ " + t("Tamamlandı"))
                    v.setTextViewText(R.id.ws_sub, if (plan.isEmpty()) "" else tf("{0} / {1} alındı", plan.size, plan.size))
                } else {
                    v.setTextViewText(R.id.ws_main, "${next.slot} · ${next.med.name}")
                    v.setTextViewText(R.id.ws_sub, tf("{0} / {1} alındı", plan.count { it.event != null }, plan.size) + " · " + next.med.doseText)
                }
            }
            v.setOnClickPendingIntent(R.id.ws_root, Notifier.openApp(ctx, 2, req = 7302))
            mgr.updateAppWidget(ids, v)
        }
        mgr.getAppWidgetIds(ComponentName(ctx, CycleWidget::class.java)).takeIf { it.isNotEmpty() }?.let { ids ->
            val s = d.settings
            val v = RemoteViews(ctx.packageName, R.layout.widget_small)
            v.setInt(R.id.ws_root, "setBackgroundResource", R.drawable.widget_bg_cycle)
            v.setTextViewText(R.id.ws_label, com.virtus.remens.data.L.brand)
            val (main, sub) = when {
                hidden() -> t("Gizli") to ""
                !s.cycleOn -> t("Sağlıklı günler") to ""
                s.goal == Goal.PREGNANT -> (CycleEngine.pregnancyWeek(d)?.let { tf("{0}. hafta", it.first) } ?: t("Gebelik")) to
                    (CycleEngine.pregnancyWeek(d)?.first?.let { com.virtus.remens.domain.Pregnancy.size(it) } ?: "")
                s.goal == Goal.PERIMENOPAUSE -> (com.virtus.remens.domain.Menopause.summary(d).daysSinceLast?.let { tf("{0} gün", it) } ?: "—") to t("son reglden beri")
                !info.hasData -> t("Veri yok") to ""
                info.inPeriod -> tf("Regl {0}. gün", info.periodDay) to info.phase.label
                info.lateDays > 0 -> tf("{0} gün gecikme", info.lateDays) to tf("Döngü {0}. gün", info.cycleDay)
                else -> tf("Döngü {0}. gün", info.cycleDay) to tf("Regle {0} gün", info.daysUntil) + " · " + info.phase.label
            }
            v.setTextViewText(R.id.ws_main, main)
            v.setTextViewText(R.id.ws_sub, sub)
            v.setOnClickPendingIntent(R.id.ws_root, Notifier.openApp(ctx, 0, req = 7303))
            mgr.updateAppWidget(ids, v)
        }
    }
}
