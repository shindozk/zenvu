package com.zenvu.app.shindozk.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.core.SoundFx
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.ProjectStore
import com.zenvu.app.shindozk.ui.components.M3
import com.zenvu.app.shindozk.ui.components.Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random

/**
 * Tela inicial do Zenvu, em Kotlin (camada de UI).
 *
 * Layout no estilo das referências de editor de vídeo: cabeçalho com avatar,
 * busca e notificações; manchete grande; chips de categoria; card herói de
 * criação; grade de projetos; e barra inferior com FAB central.
 */
class HomeScreen(private val host: MainActivity) : FrameLayout(host) {

    private val theme: Theme = host.theme
    private val projects: List<ProjectStore.Project> = host.projects
    private var selectedChip = 0
    private var chipsRow: LinearLayout? = null
    private var gridHolder: LinearLayout? = null
    private var scroll: ScrollView? = null
    private var soundIcon: M3.IconView? = null
    private val chipNames = arrayOf("Descobrir", "Criar", "Meus projetos", "Sobre")

    private fun dp(v: Float): Int = Theme.dp(host, v)
    private fun s(sound: Int) = host.s(sound)
    private fun fmt(ms: Long): String = host.fmt(ms)

    init {
        build()
    }

    /* ========================================================================
       ESTRUTURA
       ======================================================================== */
    private fun build() {
        setBackgroundColor(theme.background)

        addView(AmbientView(host), LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        scroll = ScrollView(host).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
        }
        addView(scroll, LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val content = M3.column(host)
        content.setPadding(dp(20f), 0, dp(20f), dp(40f))
        scroll!!.addView(content, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        host.applyInsets(this, content)

        content.addView(topBar(), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        content.addView(headline(), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val lpHero = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(238f))
        lpHero.topMargin = dp(18f)
        content.addView(heroCard(), lpHero)

        val lpSec = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lpSec.topMargin = dp(26f)
        content.addView(projectsHeader(), lpSec)

        gridHolder = M3.column(host)
        val lpGrid = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lpGrid.topMargin = dp(14f)
        content.addView(gridHolder, lpGrid)
        rebuildGrid()

    }

    /* ========================================================================
       CABEÇALHO: avatar · busca · notificações
       ======================================================================== */
    private fun topBar(): View {
        val row = M3.row(host)
        row.setPadding(0, dp(10f), 0, 0)
        row.gravity = Gravity.CENTER_VERTICAL

        // Logo + wordmark à esquerda
        val mark = FrameLayout(host)
        mark.background = Theme.rippleCircle(theme.primaryContainer,
                Theme.withAlpha(theme.onPrimaryContainer, 60))
        mark.clipToOutline = true
        mark.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) {
                o.setOval(0, 0, v.width, v.height)
            }
        }
        val logo = ImageView(host)
        logo.setImageResource(R.drawable.logo_zenvu)
        logo.scaleType = ImageView.ScaleType.CENTER_CROP
        mark.addView(logo, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        row.addView(mark, LinearLayout.LayoutParams(dp(40f), dp(40f)))

        val word = M3.text(host, "Zenvu", 22f, theme.onSurface, true, 0f)
        word.letterSpacing = -0.02f
        val lpWord = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lpWord.leftMargin = dp(10f)
        row.addView(word, lpWord)

        row.addView(View(host), LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        // Perfil + configurações à direita
        val avatar = FrameLayout(host)
        avatar.background = Theme.rippleCircle(theme.surfaceContainerHigh,
                Theme.withAlpha(theme.onSurface, 45))
        avatar.clipToOutline = true
        avatar.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) {
                o.setOval(0, 0, v.width, v.height)
            }
        }
        val initials = TextView(host).apply {
            text = profileInitials()
            textSize = 14f
            typeface = M3.medium()
            gravity = Gravity.CENTER
            setTextColor(theme.onPrimary)
        }
        avatar.addView(initials, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        avatar.background = Theme.rippleCircle(theme.primary,
                Theme.withAlpha(theme.onPrimary, 70))
        avatar.setOnClickListener { s(SoundFx.TAP); host.showProfile() }
        M3.pressSpring(avatar)
        row.addView(avatar, LinearLayout.LayoutParams(dp(38f), dp(38f)))

        val gear = circleIcon(Theme.ICON_LOGO) { s(SoundFx.TAP); host.showSettings() }
        val lpGear = LinearLayout.LayoutParams(dp(38f), dp(38f))
        lpGear.leftMargin = dp(10f)
        row.addView(gear, lpGear)
        return row
    }

    /** Iniciais do nome do perfil para o avatar. */
    private fun profileInitials(): String {
        val name = host.getSharedPreferences(MainActivity.SETTINGS_PREFS, 0)
                .getString("profile_name", "Você") ?: "Você"
        val parts = name.trim().split(" ").filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "V"
        if (parts.size == 1) return parts[0].take(1).uppercase()
        return (parts[0].take(1) + parts[parts.size - 1].take(1)).uppercase()
    }

    private fun circleIcon(iconType: Int, onClick: () -> Unit): View {
        val wrap = FrameLayout(host)
        wrap.background = Theme.rippleCircle(theme.surfaceContainerHigh,
                Theme.withAlpha(theme.onSurface, 45))
        M3.pressSpring(wrap)
        val icon = M3.IconView(host, iconType, theme.onSurface)
        val lp = FrameLayout.LayoutParams(dp(19f), dp(19f), Gravity.CENTER)
        wrap.addView(icon, lp)
        wrap.setOnClickListener { onClick() }
        return wrap
    }

    /* ========================================================================
       MANCHETE
       ======================================================================== */
    private fun headline(): View {
        val col = M3.column(host)
        col.setPadding(0, dp(22f), 0, dp(16f))

        val t1 = M3.text(host, "Dê vida", 34f, theme.onSurface, true, 0f)
        t1.includeFontPadding = false
        t1.letterSpacing = -0.03f
        col.addView(t1)

        val t2 = M3.text(host, "ao seu som", 34f, theme.onSurface, true, 0f)
        t2.includeFontPadding = false
        t2.letterSpacing = -0.03f
        t2.setPadding(0, dp(2f), 0, 0)
        col.addView(t2)

        val sub = M3.bodySmall(host, "Visualizers que respiram com a batida.", theme.onSurfaceVariant)
        sub.setPadding(0, dp(8f), 0, 0)
        col.addView(sub)
        return col
    }

    /* ========================================================================
       CHIPS DE CATEGORIA
       ======================================================================== */
    private fun buildChips() {
        val row = chipsRow ?: return
        row.removeAllViews()
        row.overScrollMode = View.OVER_SCROLL_NEVER
        for (i in chipNames.indices) {
            val selected = i == selectedChip
            val chip = TextView(host).apply {
                text = chipNames[i]
                textSize = 13f
                typeface = M3.medium()
                gravity = Gravity.CENTER
                setTextColor(if (selected) theme.onPaper else theme.onSurfaceVariant)
                background = Theme.rippleRound(
                        if (selected) theme.paper else theme.surfaceContainerHigh,
                        dp(20f).toFloat(), Theme.withAlpha(theme.onSurface, 45))
                setPadding(dp(16f), dp(9f), dp(16f), dp(9f))
            }
            chip.setOnClickListener { onChip(i) }
            M3.pressSpring(chip)
            val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.rightMargin = dp(8f)
            row.addView(chip, lp)
        }
    }

    private fun onChip(i: Int) {
        s(SoundFx.CHIP)
        when (i) {
            1 -> host.pickAudioForNewProject()
            2 -> showAllProjects()
            3 -> showAbout()
            else -> {
                selectedChip = i
                buildChips()
                scroll?.smoothScrollTo(0, 0)
            }
        }
    }

    /* ========================================================================
       CARD HERÓI
       ======================================================================== */
    private fun heroCard(): View {
        val card = FrameLayout(host)
        val radius = dp(28f).toFloat()
        card.background = Theme.roundRect(theme.primaryContainer, radius)
        card.clipToOutline = true
        card.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) {
                o.setRoundRect(0, 0, v.width, v.height, radius)
            }
        }

        card.addView(LiquidRibbonsView(host, theme.primary, theme.tertiary, 1f),
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT))

        val box = M3.column(host)
        box.setPadding(dp(22f), dp(20f), dp(22f), dp(20f))
        card.addView(box, LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_VERTICAL))

        val kicker = M3.labelSmall(host, "NOVO PROJETO", Theme.withAlpha(theme.onPrimaryContainer, 190))
        kicker.letterSpacing = 0.16f
        box.addView(kicker)

        val title = M3.text(host, "Seu som,", 26f, theme.onPrimaryContainer, true, 0f)
        title.letterSpacing = -0.02f
        title.setPadding(0, dp(6f), 0, 0)
        box.addView(title)
        box.addView(M3.text(host, "em movimento.", 26f, theme.onPrimaryContainer, true, 0f))

        val desc = M3.bodySmall(host,
                "Escolha uma música e o visual cuida do resto.",
                Theme.withAlpha(theme.onPrimaryContainer, 180))
        desc.setPadding(0, dp(8f), 0, dp(16f))
        box.addView(desc)

        val btn = M3.row(host)
        btn.gravity = Gravity.CENTER
        btn.setPadding(dp(22f), dp(13f), dp(26f), dp(13f))
        btn.background = Theme.rippleRound(theme.primary, dp(26f).toFloat(),
                Theme.withAlpha(theme.onPrimary, 70))
        M3.pressSpring(btn)
        btn.addView(M3.IconView(host, Theme.ICON_AUDIO, theme.onPrimary),
                LinearLayout.LayoutParams(dp(18f), dp(18f)))
        val lbl = M3.labelLarge(host, "Criar Projeto", theme.onPrimary)
        val lpLbl = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lpLbl.leftMargin = dp(10f)
        btn.addView(lbl, lpLbl)
        val lpBtn = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(btn, lpBtn)

        btn.setOnClickListener { s(SoundFx.OPEN); host.pickAudioForNewProject() }
        card.setOnClickListener { s(SoundFx.OPEN); host.pickAudioForNewProject() }
        return card
    }

    /* ========================================================================
       SEÇÃO DE PROJETOS
       ======================================================================== */
    private fun projectsHeader(): View {
        val head = M3.row(host)
        head.gravity = Gravity.CENTER_VERTICAL

        head.addView(M3.titleLarge(host, "Seus projetos", theme.onSurface),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val count = M3.labelSmall(host, projects.size.toString(), theme.onPrimary)
        count.background = Theme.roundRect(theme.primary, dp(9f).toFloat())
        count.setPadding(dp(8f), dp(2f), dp(8f), dp(2f))
        head.addView(count)

        val more = M3.iconButton(host, theme, Theme.ICON_MORE, theme.onSurfaceVariant) {
            s(SoundFx.TICK)
            showAllProjects()
        }
        val lpMore = LinearLayout.LayoutParams(dp(36f), dp(36f))
        lpMore.leftMargin = dp(6f)
        head.addView(more, lpMore)
        return head
    }

    private fun rebuildGrid() {
        val holder = gridHolder ?: return
        holder.removeAllViews()
        if (projects.isEmpty()) {
            holder.addView(emptyState(), LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            return
        }
        var idx = 0
        var i = 0
        while (i < projects.size) {
            val row = M3.row(host)
            row.gravity = Gravity.TOP
            for (j in 0..1) {
                val lp = LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                lp.rightMargin = if (j == 0) dp(6f) else 0
                lp.leftMargin = if (j == 1) dp(6f) else 0
                if (idx < projects.size) row.addView(projectTile(projects[idx], idx), lp)
                else row.addView(View(host), lp)
                idx++
            }
            val lpRow = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lpRow.bottomMargin = dp(16f)
            holder.addView(row, lpRow)
            i += 2
        }
    }

    private fun projectTile(p: ProjectStore.Project, index: Int): View {
        val tile = M3.column(host)
        M3.pressSpring(tile)

        val art = FrameLayout(host)
        val radius = dp(20f).toFloat()
        art.background = Theme.roundRect(theme.surfaceContainerHigh, radius)
        art.clipToOutline = true
        art.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) {
                o.setRoundRect(0, 0, v.width, v.height, radius)
            }
        }

        val thumb = ProjectStore.loadThumb(host, p)
        if (thumb != null) {
            val iv = ImageView(host)
            iv.setImageBitmap(thumb)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            art.addView(iv, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            val base = Config.PALETTE_PRIMARY[p.style % Config.PALETTE_PRIMARY.size]
            art.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Theme.withAlpha(base, 85), Theme.withAlpha(theme.primary, 55)))
            art.addView(
                    if (index % 2 == 0) PulseView(host) else BarsConstellationView(host),
                    FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        val dur = M3.labelSmall(host, fmt(p.durationMs), 0xFFFFFFFF.toInt())
        dur.background = Theme.roundRect(Theme.withAlpha(0xFF000000.toInt(), 150), dp(8f).toFloat())
        dur.setPadding(dp(7f), dp(2f), dp(7f), dp(2f))
        val lpDur = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.START)
        lpDur.leftMargin = dp(8f)
        lpDur.bottomMargin = dp(8f)
        art.addView(dur, lpDur)

        val more = TextView(host).apply {
            text = "\u22EE"
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = Theme.rippleCircle(Theme.withAlpha(0xFF000000.toInt(), 130),
                    Theme.withAlpha(0xFFFFFFFF.toInt(), 50))
        }
        more.setOnClickListener { s(SoundFx.TICK); host.showProjectMenu(p) }
        val lpMore = FrameLayout.LayoutParams(dp(30f), dp(30f),
                Gravity.TOP or Gravity.END)
        lpMore.rightMargin = dp(8f)
        lpMore.topMargin = dp(8f)
        art.addView(more, lpMore)

        tile.addView(art, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(104f)))

        val name = M3.labelMedium(host, p.name, theme.onSurface)
        name.maxLines = 1
        name.ellipsize = android.text.TextUtils.TruncateAt.END
        name.setPadding(dp(2f), dp(8f), dp(2f), 0)
        tile.addView(name)

        val meta = M3.labelSmall(host,
                relTime(p.updatedAt) + " · " +
                        (if (p.title.isNullOrEmpty()) "sem áudio" else p.title),
                theme.onSurfaceVariant)
        meta.maxLines = 1
        meta.ellipsize = android.text.TextUtils.TruncateAt.END
        meta.setPadding(dp(2f), dp(2f), dp(2f), 0)
        tile.addView(meta)

        tile.setOnClickListener { s(SoundFx.OPEN); host.openProject(p) }
        M3.enterStagger(tile, index)
        return tile
    }

    private fun emptyState(): View {
        val empty = M3.column(host)
        empty.gravity = Gravity.CENTER
        empty.setPadding(dp(24f), dp(30f), dp(24f), dp(30f))
        empty.background = Theme.roundRectStroke(
                Theme.withAlpha(theme.surfaceContainerHigh, 120),
                dp(26f).toFloat(), theme.outlineVariant, dp(1f))

        val orb = FrameLayout(host)
        orb.background = Theme.rippleCircle(Theme.withAlpha(theme.primary, 40), 0)
        val icon = M3.IconView(host, Theme.ICON_AUDIO, theme.primary)
        orb.addView(icon, FrameLayout.LayoutParams(dp(28f), dp(28f), Gravity.CENTER))
        val lpOrb = LinearLayout.LayoutParams(dp(58f), dp(58f))
        lpOrb.gravity = Gravity.CENTER_HORIZONTAL
        empty.addView(orb, lpOrb)

        val t1 = M3.titleMedium(host, "Nenhum projeto ainda", theme.onSurface)
        t1.gravity = Gravity.CENTER
        t1.setPadding(0, dp(12f), 0, dp(4f))
        empty.addView(t1)

        val t2 = M3.bodySmall(host,
                "Escolha uma música para criar seu primeiro visualizer.",
                theme.onSurfaceVariant)
        t2.gravity = Gravity.CENTER
        empty.addView(t2)

        val btn = M3.filledButton(host, theme, "Criar o primeiro")
        btn.setOnClickListener { s(SoundFx.OPEN); host.pickAudioForNewProject() }
        val lpBtn = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lpBtn.gravity = Gravity.CENTER_HORIZONTAL
        lpBtn.topMargin = dp(16f)
        empty.addView(btn, lpBtn)
        return empty
    }

    /* ========================================================================
       BARRA INFERIOR: navegação + FAB central
       ======================================================================== */
    private fun bottomNav(): View {
        val wrap = FrameLayout(host)
        wrap.setPadding(dp(14f), 0, dp(14f), dp(12f))

        val bar = LinearLayout(host)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(8f), dp(8f), dp(8f), dp(8f))
        bar.background = Theme.roundRectStroke(
                theme.surfaceContainer,
                dp(28f).toFloat(), Theme.withAlpha(theme.outlineVariant, 160), dp(1f))
        bar.elevation = dp(4f).toFloat()
        wrap.addView(bar, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64f), Gravity.BOTTOM))

        bar.addView(navItem(Theme.ICON_FOLDER, "Projetos") { s(SoundFx.TAP); showAllProjects() },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(navItem(Theme.ICON_STYLE, "Estilos") { s(SoundFx.TAP); showStylesInfo() },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        // slot do FAB
        bar.addView(View(host), LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val soundWrap = navItem(Theme.ICON_VOLUME, "Som") {
            s(SoundFx.TOGGLE_ON)
            host.sfx.enabled = !host.sfx.enabled
            host.getSharedPreferences(MainActivity.SETTINGS_PREFS, 0).edit()
                    .putBoolean("sound", host.sfx.enabled).apply()
            refreshSoundIcon()
        }
        soundIcon = soundWrap.getChildAt(0) as M3.IconView
        bar.addView(soundWrap, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(navItem(Theme.ICON_LOGO, "Sobre") { s(SoundFx.TAP); showAbout() },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val fab = FrameLayout(host)
        fab.background = Theme.rippleCircle(theme.primary, Theme.withAlpha(theme.onPrimary, 70))
        fab.elevation = dp(16f).toFloat()
        M3.pressSpring(fab)
        val plus = M3.IconView(host, Theme.ICON_PLUS, theme.onPrimary)
        fab.addView(plus, FrameLayout.LayoutParams(dp(24f), dp(24f), Gravity.CENTER))
        fab.setOnClickListener { s(SoundFx.OPEN); host.pickAudioForNewProject() }
        val lpFab = FrameLayout.LayoutParams(dp(58f), dp(58f), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        lpFab.bottomMargin = dp(15f)
        wrap.addView(fab, lpFab)
        return wrap
    }

    private fun navItem(iconType: Int, label: String, onClick: () -> Unit): LinearLayout {
        val col = M3.column(host)
        col.gravity = Gravity.CENTER
        val icon = M3.IconView(host, iconType, theme.onSurfaceVariant)
        col.addView(icon, LinearLayout.LayoutParams(dp(20f), dp(20f)))
        val t = M3.labelSmall(host, label, theme.onSurfaceVariant)
        t.gravity = Gravity.CENTER
        t.setPadding(0, dp(3f), 0, 0)
        col.addView(t)
        col.setOnClickListener { onClick() }
        M3.pressSpring(col)
        return col
    }

    private fun refreshSoundIcon() {
        soundIcon?.setIcon(
                if (host.sfx.enabled) Theme.ICON_VOLUME else Theme.ICON_VOLUME_OFF,
                theme.onSurfaceVariant)
    }

    /* ========================================================================
       DIÁLOGOS
       ======================================================================== */
    private fun showAllProjects() {
        val d = host.makeDialog()
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)

        val header = M3.row(host)
        panel.addView(header)
        header.addView(M3.titleMedium(host, "Seus projetos", theme.onSurface),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(M3.iconButton(host, theme, Theme.ICON_CLOSE, theme.onSurfaceVariant) {
            d.dismiss()
        })

        val sv = ScrollView(host)
        sv.isVerticalScrollBarEnabled = false
        panel.addView(sv, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300f)))

        val list = M3.column(host)
        list.setPadding(0, dp(8f), 0, 0)
        sv.addView(list, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        if (projects.isEmpty()) {
            list.addView(M3.bodySmall(host, "Nenhum projeto ainda.", theme.onSurfaceVariant))
        }
        for (p in projects) list.addView(projectRow(p, d))
        d.show()
    }

    private fun projectRow(p: ProjectStore.Project, d: android.app.Dialog): View {
        val row = M3.row(host)
        row.setPadding(dp(6f), dp(8f), dp(6f), dp(8f))
        row.background = Theme.rippleRound(0, dp(14f).toFloat(),
                Theme.withAlpha(theme.onSurface, 25))

        val tw = FrameLayout(host)
        val r = dp(8f).toFloat()
        tw.background = Theme.roundRect(theme.surfaceContainerHigh, r)
        tw.clipToOutline = true
        tw.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) {
                o.setRoundRect(0, 0, v.width, v.height, r)
            }
        }
        val thumb = ProjectStore.loadThumb(host, p)
        if (thumb != null) {
            val iv = ImageView(host)
            iv.setImageBitmap(thumb)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            tw.addView(iv, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            val icon = M3.IconView(host, Theme.ICON_STYLE, theme.onSurfaceVariant)
            tw.addView(icon, FrameLayout.LayoutParams(dp(16f), dp(16f), Gravity.CENTER))
        }
        row.addView(tw, LinearLayout.LayoutParams(dp(56f), dp(34f)))

        val col = M3.column(host)
        val lpCol = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lpCol.leftMargin = dp(12f)
        row.addView(col, lpCol)
        col.addView(M3.titleSmall(host, p.name, theme.onSurface))
        val meta = (if (p.title.isNullOrEmpty()) "Sem áudio" else p.title) +
                " · " + fmt(p.durationMs) + " · " + relTime(p.updatedAt)
        col.addView(M3.bodySmall(host, meta, theme.onSurfaceVariant))

        val more = TextView(host).apply {
            text = "\u22EE"
            textSize = 16f
            setTextColor(theme.onSurfaceVariant)
            gravity = Gravity.CENTER
            setPadding(dp(10f), 0, dp(10f), 0)
        }
        more.setOnClickListener { s(SoundFx.TICK); d.dismiss(); host.showProjectMenu(p) }
        row.addView(more)

        row.setOnClickListener { s(SoundFx.OPEN); d.dismiss(); host.openProject(p) }
        return row
    }

    private fun showStylesInfo() {
        val d = host.makeDialog()
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        panel.addView(M3.titleMedium(host, "Estilos de visualizer", theme.onSurface))
        panel.addView(M3.bodySmall(host,
                "Escolha o estilo no editor, na aba Visual.", theme.onSurfaceVariant))
        for (name in Config.STYLE_NAMES) {
            val t = M3.bodyMedium(host, "•  $name", theme.onSurface)
            t.setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
            panel.addView(t)
        }
        val ok = M3.filledButton(host, theme, "Entendi")
        ok.setOnClickListener { d.dismiss() }
        val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(12f)
        panel.addView(ok, lp)
        d.show()
    }

    private fun showAbout() {
        val d = host.makeDialog()
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        panel.addView(M3.titleMedium(host, "Zenvu", theme.onSurface))
        panel.addView(M3.bodySmall(host,
                "Estúdio de visualizers de áudio para vídeos no estilo NCS, TrapNation e ChillNation.",
                theme.onSurfaceVariant))
        val row = M3.row(host)
        row.setPadding(0, dp(10f), 0, 0)
        val chip = M3.labelSmall(host, "com.zenvu.app.shindozk", theme.onSurfaceVariant)
        chip.background = Theme.roundRect(theme.surfaceContainerHighest, dp(8f).toFloat())
        chip.setPadding(dp(8f), dp(4f), dp(8f), dp(4f))
        row.addView(chip)
        panel.addView(row)
        val ok = M3.filledButton(host, theme, "Fechar")
        ok.setOnClickListener { d.dismiss() }
        val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(14f)
        panel.addView(ok, lp)
        d.show()
    }

    private fun relTime(ms: Long): String {
        val d = System.currentTimeMillis() - ms
        if (d < 60_000) return "agora"
        if (d < 3_600_000) return "${d / 60_000} min"
        if (d < 86_400_000) return "${d / 3_600_000} h"
        if (d < 7L * 86_400_000) return "${d / 86_400_000} d"
        return SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(ms))
    }

    /* ========================================================================
       FUNDO AMBIENTE (lavagens de cor + partículas sutis)
       ======================================================================== */
    private inner class AmbientView(context: android.content.Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val px = FloatArray(16)
        private val py = FloatArray(16)
        private val pr = FloatArray(16)
        private val pv = FloatArray(16)
        private val t0 = System.nanoTime()

        init {
            val rng = Random(5)
            for (i in px.indices) {
                px[i] = rng.nextFloat()
                py[i] = rng.nextFloat()
                pr[i] = 0.6f + rng.nextFloat() * 1.6f
                pv[i] = 0.004f + rng.nextFloat() * 0.012f
            }
        }

        override fun onDraw(c: Canvas) {
            val t = (System.nanoTime() - t0) / 1_000_000_000f
            val w = width
            val h = height
            c.drawColor(theme.background)

            p.shader = RadialGradient(w * 0.1f, h * 0.04f, w * 1.1f,
                    intArrayOf(0x337C4DFF, 0x00000000), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = RadialGradient(w * 0.95f, h * 0.8f, w * 0.9f,
                    intArrayOf(0x2222D3EE, 0x00000000), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = null

            for (i in px.indices) {
                val yy = ((py[i] - t * pv[i]) % 1f + 1f) % 1f
                val xx = px[i] + Math.sin((t * 0.25f + i).toDouble()).toFloat() * 0.012f
                val a = (12 + 16 * (0.5f + 0.5f * Math.sin((t * 0.7f + i * 1.7f).toDouble()))).toInt()
                p.color = Theme.withAlpha(0xFFFFFFFF.toInt(), a)
                c.drawCircle(xx * w, yy * h, pr[i] * resources.displayMetrics.density, p)
            }
            postInvalidateOnAnimation()
        }
    }

    /** Fitas de luz líquidas no card herói. */
    private inner class LiquidRibbonsView(
            context: android.content.Context, private val c1: Int, private val c2: Int,
            private val alphaScale: Float
    ) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val t0 = System.nanoTime()

        init {
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(c: Canvas) {
            val t = (System.nanoTime() - t0) / 1_000_000_000f
            val w = width
            val h = height
            if (w <= 0 || h <= 0) return
            for (i in 0..3) {
                path.reset()
                val base = h * (0.18f + i * 0.22f)
                path.moveTo(-dp(30f).toFloat(), base)
                var x = 0f
                while (x <= w + dp(30f)) {
                    val u = x / w
                    val y = base +
                            Math.sin((u * 3.4f + t * 0.55f + i * 1.4f).toDouble()).toFloat() * h * 0.10f +
                            Math.sin((u * 7.5f - t * 0.35f + i * 0.8f).toDouble()).toFloat() * h * 0.035f
                    path.lineTo(x, y)
                    x += dp(10f)
                }
                p.shader = LinearGradient(0f, 0f, w.toFloat(), 0f, c1, c2, Shader.TileMode.CLAMP)
                p.strokeWidth = dp(34f).toFloat()
                p.alpha = (13 * alphaScale).toInt()
                c.drawPath(path, p)
                p.strokeWidth = dp(16f).toFloat()
                p.alpha = (26 * alphaScale).toInt()
                c.drawPath(path, p)
                p.strokeWidth = dp(2.5f).toFloat()
                p.alpha = (80 * alphaScale).toInt()
                c.drawPath(path, p)
            }
            postInvalidateOnAnimation()
        }
    }

    /** Prévia abstrata: pulso radial suave. */
    private inner class PulseView(context: android.content.Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val t0 = System.nanoTime()

        override fun onDraw(c: Canvas) {
            val t = (System.nanoTime() - t0) / 1_000_000_000f
            val cx = width / 2f
            val cy = height / 2f
            val base = minOf(width, height) * 0.5f
            p.style = Paint.Style.STROKE
            p.strokeWidth = dp(1.3f).toFloat()
            for (i in 0..2) {
                val ph = (t * 0.45f + i * 0.33f) % 1f
                val r = base * (0.32f + ph * 0.62f)
                val a = (120 * (1f - ph)).toInt()
                p.color = Theme.withAlpha(if (i % 2 == 0) 0xFF22D3EE.toInt() else 0xFF8B5CF6.toInt(), a)
                c.drawCircle(cx, cy, r, p)
            }
            p.style = Paint.Style.FILL
            p.color = Theme.withAlpha(0xFF8B5CF6.toInt(), 70)
            c.drawCircle(cx, cy, base * 0.26f + Math.sin((t * 2f).toDouble()).toFloat() * dp(1.4f), p)
            postInvalidateOnAnimation()
        }
    }

    /** Prévia abstrata: constelação de barras fluidas. */
    private inner class BarsConstellationView(context: android.content.Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val t0 = System.nanoTime()

        override fun onDraw(c: Canvas) {
            val t = (System.nanoTime() - t0) / 1_000_000_000f
            val w = width
            val h = height
            val cx = w / 2f
            val cy = h * 0.64f
            val inner = minOf(w, h) * 0.16f
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = dp(2.2f).toFloat()
            val n = 13
            for (i in 0 until n) {
                val ang = Math.toRadians((198 + i * (144f / (n - 1))).toDouble()).toFloat()
                val len = minOf(w, h) * (0.12f + 0.24f *
                        (0.5f + 0.5f * Math.sin((t * 1.7f + i * 0.6f).toDouble()).toFloat()))
                val x0 = cx + Math.cos(ang.toDouble()).toFloat() * inner
                val y0 = cy + Math.sin(ang.toDouble()).toFloat() * inner
                val x1 = cx + Math.cos(ang.toDouble()).toFloat() * (inner + len)
                val y1 = cy + Math.sin(ang.toDouble()).toFloat() * (inner + len)
                val col = Theme.blend(0xFF22D3EE.toInt(), 0xFF8B5CF6.toInt(), i / (n - 1).toFloat())
                p.color = Theme.withAlpha(col, 175)
                c.drawLine(x0, y0, x1, y1, p)
            }
            postInvalidateOnAnimation()
        }
    }
}
