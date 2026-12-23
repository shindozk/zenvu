package com.zenvu.app.shindozk.ui

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.zenvu.app.shindozk.core.SoundFx
import com.zenvu.app.shindozk.ui.components.M3
import com.zenvu.app.shindozk.ui.components.Theme
import java.util.Random

/**
 * Telas de conta em Kotlin: Configurações e Perfil.
 * Layout escuro em cartões, no estilo das referências do app.
 */
internal abstract class AccountScreen(val host: MainActivity) : FrameLayout(host) {

    val theme: Theme = host.theme

    fun dp(v: Float): Int = Theme.dp(host, v)
    fun s(sound: Int) = host.s(sound)
    fun prefs() = host.getSharedPreferences(MainActivity.SETTINGS_PREFS, 0)

    /** Fundo escuro com uma lavagem radial suave no topo. */
    fun applyBackground() {
        setBackgroundColor(theme.background)
        addView(AmbientWash(host), LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    fun pageHeader(title: String, action: Int, onAction: () -> Unit): View {
        val row = M3.row(host)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(4f), dp(6f), 0, dp(4f))

        row.addView(M3.headlineMedium(host, title, theme.onSurface),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val btn = FrameLayout(host)
        btn.background = Theme.rippleCircle(theme.surfaceContainerHigh,
                Theme.withAlpha(theme.onSurface, 45))
        M3.pressSpring(btn)
        val icon = M3.IconView(host, action, theme.onSurfaceVariant)
        btn.addView(icon, FrameLayout.LayoutParams(dp(18f), dp(18f), Gravity.CENTER))
        btn.setOnClickListener { onAction() }
        row.addView(btn, LinearLayout.LayoutParams(dp(38f), dp(38f)))
        return row
    }

    fun sectionLabel(text: String): TextView {
        val t = M3.labelMedium(host, text, theme.primary)
        t.letterSpacing = 0.06f
        t.setPadding(dp(8f), dp(20f), 0, dp(8f))
        return t
    }

    fun card(): LinearLayout {
        val c = M3.column(host)
        c.background = Theme.roundRect(theme.surfaceContainer, dp(22f).toFloat())
        val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10f)
        c.layoutParams = lp
        return c
    }

    fun iconTile(iconType: Int): View {
        val tile = FrameLayout(host)
        tile.background = Theme.roundRect(theme.primaryContainer, dp(12f).toFloat())
        val icon = M3.IconView(host, iconType, theme.onPrimaryContainer)
        tile.addView(icon, FrameLayout.LayoutParams(dp(18f), dp(18f), Gravity.CENTER))
        return tile
    }

    fun chevron(): View {
        val v = M3.IconView(host, Theme.ICON_BACK, theme.onSurfaceVariant)
        v.rotation = 180f
        return v
    }

    fun divider(): View {
        val line = View(host)
        line.setBackgroundColor(Theme.withAlpha(theme.outlineVariant, 200))
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(0.8f))
        lp.leftMargin = dp(60f)
        line.layoutParams = lp
        return line
    }

    /** Linha de configuração: ícone + título/subtítulo + acessório (chip, switch ou seta). */
    fun settingRow(
        iconType: Int,
        title: String,
        subtitle: String?,
        trailing: View? = null,
        onClick: (() -> Unit)? = null
    ): View {
        val row = M3.row(host)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(14f), dp(12f), dp(14f), dp(12f))

        row.addView(iconTile(iconType),
                LinearLayout.LayoutParams(dp(38f), dp(38f)))

        val col = M3.column(host)
        val lpCol = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lpCol.leftMargin = dp(14f)
        row.addView(col, lpCol)
        col.addView(M3.titleSmall(host, title, theme.onSurface))
        if (!subtitle.isNullOrEmpty()) {
            val sub = M3.bodySmall(host, subtitle, theme.onSurfaceVariant)
            sub.setPadding(0, dp(2f), 0, 0)
            col.addView(sub)
        }

        if (trailing != null) {
            row.addView(trailing)
        } else if (onClick != null) {
            row.addView(chevron(), LinearLayout.LayoutParams(dp(18f), dp(18f)))
        }

        if (onClick != null) {
            row.setOnClickListener { s(SoundFx.TAP); onClick() }
            M3.pressSpring(row)
        }
        return row
    }

    fun switchRow(iconType: Int, title: String, subtitle: String,
                  checked: Boolean, onChange: (Boolean) -> Unit): View {
        val sw = Switch(host)
        sw.isChecked = checked
        sw.thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(theme.primary, theme.outline))
        sw.trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Theme.withAlpha(theme.primary, 110), theme.surfaceContainerHighest))
        sw.setOnCheckedChangeListener { _, isChecked ->
            s(if (isChecked) SoundFx.TOGGLE_ON else SoundFx.TOGGLE_OFF)
            onChange(isChecked)
        }
        return settingRow(iconType, title, subtitle, sw)
    }

    fun valueChip(text: String): TextView {
        val chip = M3.labelSmall(host, text, theme.onPrimaryContainer)
        chip.background = Theme.roundRect(theme.primaryContainer, dp(8f).toFloat())
        chip.setPadding(dp(8f), dp(3f), dp(8f), dp(3f))
        return chip
    }

    fun toast(text: String) {
        Toast.makeText(host, text, Toast.LENGTH_SHORT).show()
    }

    fun panelDialog(title: String): Dialog {
        val d = host.makeDialog()
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        panel.addView(M3.titleMedium(host, title, theme.onSurface))
        return d
    }

    private inner class AmbientWash(context: Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val t0 = System.nanoTime()

        override fun onDraw(c: Canvas) {
            val t = (System.nanoTime() - t0) / 1_000_000_000f
            val w = width
            val h = height
            c.drawColor(theme.background)
            p.shader = RadialGradient(w * 0.85f, h * 0.03f, w * 0.95f,
                    intArrayOf(0x2E7C4DFF, 0x00000000), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = RadialGradient(w * 0.05f, h * 0.55f, w * 0.8f,
                    intArrayOf(0x1A22D3EE, 0x00000000), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = null
            if (t < 1e9f) postInvalidateOnAnimation()
        }
    }
}

/* ============================================================================
   CONFIGURAÇÕES
   ============================================================================ */
internal class SettingsScreen(host: MainActivity) : AccountScreen(host) {

    private val previewRes: Int
        get() = prefs().getInt("preview_res", 960)

    init {
        build()
    }

    private fun build() {
        applyBackground()

        val scroll = ScrollView(host)
        scroll.isVerticalScrollBarEnabled = false
        addView(scroll, LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val content = M3.column(host)
        content.setPadding(dp(16f), 0, dp(16f), dp(30f))
        scroll.addView(content, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        host.applyInsets(this, content)

        content.addView(pageHeader("Configurações", Theme.ICON_CLOSE) {
            s(SoundFx.SHEET_CLOSE)
            host.backToHome()
        })

        // ---------------- Aparência ----------------
        content.addView(sectionLabel("Aparência"))

        val themeCard = card()
        val accent = prefs().getInt("accent", 0)
        themeCard.addView(settingRow(Theme.ICON_PALETTE, "Tema",
                "Escolha seu esquema de cores preferido",
                valueChip(Theme.ACCENT_NAMES[accent.coerceIn(0, Theme.ACCENT_NAMES.size - 1)])) {
            pickTheme()
        })
        content.addView(themeCard)

        val langCard = card()
        langCard.addView(settingRow(Theme.ICON_TEXT, "Idioma", "Português") {
            val d = panelDialog("Idioma")
            val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
            val msg = M3.bodySmall(host,
                    "O Zenvu está em português. Outros idiomas chegam em breve.",
                    theme.onSurfaceVariant)
            msg.setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
            panel.addView(msg)
            val ok = M3.filledButton(host, theme, "Entendi")
            ok.setOnClickListener { d.dismiss() }
            panel.addView(ok, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            d.show()
        })
        content.addView(langCard)

        // ---------------- Editor ----------------
        content.addView(sectionLabel("Editor"))

        val perfCard = card()
        val resLabel = when {
            previewRes >= 1080 -> "Alta"
            previewRes >= 720 -> "Equilibrada"
            else -> "Desempenho"
        }
        perfCard.addView(settingRow(Theme.ICON_STYLE, "Qualidade do preview", resLabel) {
            val d = panelDialog("Qualidade do preview")
            val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
            val names = arrayOf("Alta (1080)", "Equilibrada (720)", "Desempenho (480)")
            val sides = intArrayOf(1080, 720, 480)
            for (i in names.indices) {
                val row = M3.row(host)
                row.setPadding(dp(6f), dp(12f), dp(6f), dp(12f))
                row.background = Theme.rippleRound(0, dp(12f).toFloat(),
                        Theme.withAlpha(theme.onSurface, 30))
                row.gravity = Gravity.CENTER_VERTICAL
                row.addView(M3.bodyMedium(host, names[i], theme.onSurface),
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                if (previewRes == sides[i]) {
                    row.addView(M3.IconView(host, Theme.ICON_CHECK, theme.primary),
                            LinearLayout.LayoutParams(dp(16f), dp(16f)))
                }
                row.setOnClickListener {
                    s(SoundFx.CHIP)
                    prefs().edit().putInt("preview_res", sides[i]).apply()
                    d.dismiss()
                    host.showSettings()
                }
                panel.addView(row)
            }
            d.show()
        })
        content.addView(perfCard)

        val fpsCard = card()
        fpsCard.addView(switchRow(Theme.ICON_BEAT, "Limitar preview a 30 fps",
                "Menos trabalho por quadro em vídeos pesados",
                prefs().getBoolean("preview_30fps", false)) { on ->
            prefs().edit().putBoolean("preview_30fps", on).apply()
        })
        content.addView(fpsCard)

        val soundCard = card()
        soundCard.addView(switchRow(Theme.ICON_VOLUME, "Som da interface",
                "Efeitos sonoros nos toques e transições", host.sfx.enabled) { on ->
            host.sfx.enabled = on
            prefs().edit().putBoolean("sound", on).apply()
        })
        content.addView(soundCard)

        // ---------------- Feedback ----------------
        content.addView(sectionLabel("Feedback"))

        val fbCard = card()
        fbCard.addView(settingRow(Theme.ICON_TEXT, "Feedback",
                "Problema, sugestão…") { shareFeedback() })
        content.addView(fbCard)

        val aboutCard = card()
        aboutCard.addView(settingRow(Theme.ICON_LOGO, "Sobre o Zenvu",
                "Versão instalada e pacote") { showAbout() })
        content.addView(aboutCard)
    }

    private fun pickTheme() {
        val d = panelDialog("Tema")
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        val accent = prefs().getInt("accent", 0)
        for (i in Theme.ACCENT_NAMES.indices) {
            val row = M3.row(host)
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(8f), dp(10f), dp(8f), dp(10f))
            row.background = Theme.rippleRound(0, dp(12f).toFloat(),
                    Theme.withAlpha(theme.onSurface, 30))

            val dot = View(host)
            dot.background = Theme.roundRect(Theme.ACCENT_COLORS[i], dp(10f).toFloat())
            row.addView(dot, LinearLayout.LayoutParams(dp(22f), dp(22f)))

            val label = M3.bodyMedium(host, Theme.ACCENT_NAMES[i], theme.onSurface)
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.leftMargin = dp(12f)
            row.addView(label, lp)

            if (i == accent) {
                row.addView(M3.IconView(host, Theme.ICON_CHECK, theme.primary),
                        LinearLayout.LayoutParams(dp(16f), dp(16f)))
            }

            row.setOnClickListener {
                s(SoundFx.CHIP)
                prefs().edit().putInt("accent", i).apply()
                d.dismiss()
                host.recreate()
            }
            panel.addView(row)
        }
        d.show()
    }

    private fun shareFeedback() {
        s(SoundFx.TAP)
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_SUBJECT, "Feedback do Zenvu")
        intent.putExtra(Intent.EXTRA_TEXT,
                "Olá! Um feedback sobre o Zenvu (com.zenvu.app.shindozk):\n\n")
        try {
            host.startActivity(Intent.createChooser(intent, "Enviar feedback"))
        } catch (e: Exception) {
            toast("Nenhum app para enviar o feedback")
        }
    }

    private fun showAbout() {
        val d = panelDialog("Zenvu")
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        val version = try {
            val info = host.packageManager.getPackageInfo(host.packageName, 0)
            "${info.versionName} (${info.versionCode})"
        } catch (e: Exception) {
            "?"
        }
        val msg = M3.bodySmall(host,
                "Estúdio de visualizers de áudio.\nVersão $version\nPacote com.zenvu.app.shindozk",
                theme.onSurfaceVariant)
        msg.setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
        panel.addView(msg)
        val ok = M3.filledButton(host, theme, "Fechar")
        ok.setOnClickListener { d.dismiss() }
        panel.addView(ok, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        d.show()
    }
}

/* ============================================================================
   PERFIL
   ============================================================================ */
internal class ProfileScreen(host: MainActivity) : AccountScreen(host) {

    private fun profileName(): String = prefs().getString("profile_name", "Você") ?: "Você"
    private fun profileBio(): String = prefs().getString("profile_bio",
            "Criando visualizers que respiram com o som.") ?: ""

    init {
        build()
    }

    private fun build() {
        applyBackground()

        val scroll = ScrollView(host)
        scroll.isVerticalScrollBarEnabled = false
        addView(scroll, LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val content = M3.column(host)
        content.setPadding(0, 0, 0, dp(30f))
        scroll.addView(content, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        host.applyInsets(this, content)

        // ---------------- Banner + avatar ----------------
        val bannerWrap = FrameLayout(host)
        // Banner de 150dp + metade do avatar (46dp) que se sobrepõe a ele
        content.addView(bannerWrap, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(196f)))

        val banner = BannerView(host)
        bannerWrap.addView(banner, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(150f), Gravity.TOP))

        val back = FrameLayout(host)
        back.background = Theme.rippleCircle(Theme.withAlpha(0xFF000000.toInt(), 90),
                Theme.withAlpha(0xFFFFFFFF.toInt(), 50))
        M3.pressSpring(back)
        val backIcon = M3.IconView(host, Theme.ICON_BACK, theme.onSurface)
        back.addView(backIcon, FrameLayout.LayoutParams(dp(18f), dp(18f), Gravity.CENTER))
        back.setOnClickListener { s(SoundFx.TAP); host.backToHome() }
        val lpBack = FrameLayout.LayoutParams(dp(38f), dp(38f))
        lpBack.gravity = Gravity.TOP or Gravity.START
        lpBack.topMargin = dp(10f)
        lpBack.leftMargin = dp(14f)
        bannerWrap.addView(back, lpBack)

        val avatar = FrameLayout(host)
        avatar.background = Theme.roundRectStroke(theme.background, dp(48f).toFloat(),
                theme.primary, dp(3f))
        avatar.clipToOutline = true
        avatar.outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(v: View, o: android.graphics.Outline) {
                o.setOval(0, 0, v.width, v.height)
            }
        }
        val initials = TextView(host).apply {
            text = initialsOf(profileName())
            textSize = 30f
            typeface = M3.medium()
            gravity = Gravity.CENTER
            setTextColor(theme.onPrimary)
        }
        avatar.addView(initials, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val lpAvatar = FrameLayout.LayoutParams(dp(92f), dp(92f))
        lpAvatar.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        lpAvatar.bottomMargin = 0
        bannerWrap.addView(avatar, lpAvatar)

        // ---------------- Nome + ID ----------------
        val name = M3.text(host, profileName(), 26f, theme.onSurface, true, 0f)
        name.gravity = Gravity.CENTER
        name.setPadding(0, dp(4f), 0, 0)
        content.addView(name)

        val idRow = M3.row(host)
        idRow.gravity = Gravity.CENTER
        idRow.setPadding(0, dp(8f), 0, dp(16f))
        val idChip = M3.labelSmall(host, "ID: " + deviceId(), theme.onSurfaceVariant)
        idChip.background = Theme.roundRect(theme.surfaceContainerHigh, dp(20f).toFloat())
        idChip.setPadding(dp(12f), dp(5f), dp(12f), dp(5f))
        idRow.addView(idChip)
        val copy = M3.IconView(host, Theme.ICON_COPY, theme.onSurfaceVariant)
        copy.setOnClickListener {
            s(SoundFx.TICK)
            val cm = host.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("ID", deviceId()))
            toast("ID copiado")
        }
        val lpCopy = LinearLayout.LayoutParams(dp(16f), dp(16f))
        lpCopy.leftMargin = dp(8f)
        idRow.addView(copy, lpCopy)
        content.addView(idRow)

        // ---------------- Bio ----------------
        val bioCard = card()
        bioCard.setPadding(dp(14f), dp(14f), dp(14f), dp(16f))
        val bioHead = M3.row(host)
        bioHead.gravity = Gravity.CENTER_VERTICAL
        bioCard.addView(bioHead)
        bioHead.addView(M3.IconView(host, Theme.ICON_EDIT, theme.onSurfaceVariant),
                LinearLayout.LayoutParams(dp(16f), dp(16f)))
        val bioTitle = M3.titleSmall(host, "Biografia", theme.onSurface)
        val lpBioTitle = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lpBioTitle.leftMargin = dp(8f)
        bioHead.addView(bioTitle, lpBioTitle)
        val bioEdit = M3.tonalButton(host, theme, "Editar")
        bioEdit.setOnClickListener { editField("Editar biografia", "profile_bio", profileBio()) }
        bioHead.addView(bioEdit)

        val bio = M3.bodyMedium(host, profileBio(), theme.onSurfaceVariant)
        bio.setPadding(0, dp(10f), 0, 0)
        bioCard.addView(bio)
        content.addView(bioCard)

        // ---------------- Conta ----------------
        val accountCard = card()
        accountCard.addView(settingRow(Theme.ICON_LOGO, "Informações da Conta",
                "Nome, ID do aparelho e versão") { showAccountInfo() })
        accountCard.addView(divider())
        accountCard.addView(settingRow(Theme.ICON_STYLE, "Configurações da Conta",
                "Tema, sons e desempenho") { host.showSettings() })
        content.addView(accountCard)

        // ---------------- Preferências ----------------
        val prefCard = card()
        prefCard.addView(settingRow(Theme.ICON_AUDIO, "Notificações",
                "Avisos de exportação em segundo plano") { showNotifications() })
        prefCard.addView(divider())
        prefCard.addView(settingRow(Theme.ICON_PRESETS, "Sincronizar Configurações",
                "Tudo é salvo neste aparelho") { showSync() })
        prefCard.addView(divider())
        prefCard.addView(settingRow(Theme.ICON_LOGO, "Privacidade",
                "Como o Zenvu trata seus dados") { showPrivacy() })
        content.addView(prefCard)

        // Editar nome tocando nele
        name.setOnClickListener { editField("Editar nome", "profile_name", profileName()) }
    }

    private fun initialsOf(name: String): String {
        val parts = name.trim().split(" ").filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "V"
        if (parts.size == 1) return parts[0].take(1).uppercase()
        return (parts[0].take(1) + parts[parts.size - 1].take(1)).uppercase()
    }

    private fun deviceId(): String {
        val p = prefs()
        var id = p.getString("profile_id", null)
        if (id == null) {
            val rng = Random()
            id = buildString {
                repeat(12) { append("0123456789abcdef"[rng.nextInt(16)]) }
            }
            p.edit().putString("profile_id", id).apply()
        }
        return id!!
    }

    private fun editField(title: String, key: String, value: String) {
        s(SoundFx.TAP)
        val d = panelDialog(title)
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)

        val et = EditText(host)
        et.setText(value)
        et.setSingleLine(true)
        et.setTextSize(14f)
        et.setTextColor(theme.onSurface)
        et.setBackground(Theme.roundRectStroke(theme.surfaceContainerHighest,
                dp(12f).toFloat(), theme.outlineVariant, dp(1f)))
        et.setPadding(dp(12f), dp(8f), dp(12f), dp(8f))
        panel.addView(et, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val buttons = M3.row(host)
        buttons.gravity = Gravity.END
        buttons.setPadding(0, dp(12f), 0, 0)
        panel.addView(buttons)

        val cancel = M3.textButton(host, theme, "Cancelar")
        cancel.setOnClickListener { d.dismiss() }
        buttons.addView(cancel)

        val ok = M3.filledButton(host, theme, "Salvar")
        val lpOk = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lpOk.leftMargin = dp(8f)
        ok.setOnClickListener {
            val text = et.text.toString().trim()
            if (text.isNotEmpty()) {
                prefs().edit().putString(key, text).apply()
                s(SoundFx.SUCCESS)
                d.dismiss()
                host.showProfile()
            }
        }
        buttons.addView(ok, lpOk)
        d.show()
        et.requestFocus()
    }

    private fun showAccountInfo() {
        val d = panelDialog("Informações da Conta")
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        val version = try {
            val info = host.packageManager.getPackageInfo(host.packageName, 0)
            "${info.versionName} (${info.versionCode})"
        } catch (e: Exception) {
            "?"
        }
        val details = M3.bodySmall(host,
                "Nome: ${profileName()}\nID: ${deviceId()}\nAparelho: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n" +
                        "Android ${android.os.Build.VERSION.RELEASE}\nZenvu $version",
                theme.onSurfaceVariant)
        details.setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
        panel.addView(details)
        val edit = M3.filledButton(host, theme, "Editar nome")
        edit.setOnClickListener { d.dismiss(); editField("Editar nome", "profile_name", profileName()) }
        panel.addView(edit, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        d.show()
    }

    private fun showNotifications() {
        val d = panelDialog("Notificações")
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        val msg = M3.bodySmall(host,
                "O Zenvu avisa quando uma exportação termina, mesmo com a folha fechada. " +
                        "Se as notificações estiverem bloqueadas, permita em Configurações do Android → Apps → Zenvu → Notificações.",
                theme.onSurfaceVariant)
        msg.setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
        panel.addView(msg)
        val ok = M3.filledButton(host, theme, "Entendi")
        ok.setOnClickListener { d.dismiss() }
        panel.addView(ok, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        d.show()
    }

    private fun showSync() {
        val d = panelDialog("Sincronizar Configurações")
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        val msg = M3.bodySmall(host,
                "Seus projetos e ajustes ficam salvos neste aparelho, sem enviar nada para a internet. " +
                        "Para levar a outro aparelho, copie a pasta de dados do Zenvu em um backup do Android.",
                theme.onSurfaceVariant)
        msg.setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
        panel.addView(msg)
        val ok = M3.filledButton(host, theme, "Entendi")
        ok.setOnClickListener { d.dismiss() }
        panel.addView(ok, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        d.show()
    }

    private fun showPrivacy() {
        val d = panelDialog("Privacidade")
        val panel = d.findViewById<LinearLayout>(MainActivity.ANDROID_ID_PANEL)
        val msg = M3.bodySmall(host,
                "O Zenvu funciona offline: sua música, seus vídeos e seus projetos não saem do aparelho. " +
                        "O app não pede login nem coleta dados de uso.",
                theme.onSurfaceVariant)
        msg.setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
        panel.addView(msg)
        val ok = M3.filledButton(host, theme, "Entendi")
        ok.setOnClickListener { d.dismiss() }
        panel.addView(ok, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        d.show()
    }

    /** Banner com gradiente animado suave. */
    private class BannerView(context: Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val t0 = System.nanoTime()

        override fun onDraw(c: Canvas) {
            val t = (System.nanoTime() - t0) / 1_000_000_000f
            val w = width
            val h = height
            if (w <= 0 || h <= 0) return
            p.shader = android.graphics.LinearGradient(
                    -w * 0.2f + kotlin.math.sin(t * 0.4f) * w * 0.2f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(0xFF7C4DFF.toInt(), 0xFFB85CFF.toInt(), 0xFFFF5C8A.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = RadialGradient(w * 0.8f, h * 0.2f, w * 0.7f,
                    intArrayOf(0x33FFFFFF, 0x00000000), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = null
            postInvalidateOnAnimation()
        }
    }
}
