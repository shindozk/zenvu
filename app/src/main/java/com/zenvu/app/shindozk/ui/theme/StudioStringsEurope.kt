package com.zenvu.app.shindozk.ui.theme

/**
 * European & Turkish language packs built on top of [EnglishStrings] so every field
 * is always non-null and safely populated.
 */
internal fun buildFrenchStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "fr",
        common = CommonStrings(
            back = "Retour", save = "Enregistrer", cancel = "Annuler",
            close = "Fermer", ok = "OK", remove = "Supprimer", active = "Actif", now = "Maintenant"
        ),
        home = en.home.copy(
            heroKicker = "STUDIO GPU · OPENGL ES 3.0",
            heroTitle = "Commencer à créer",
            newProject = "Nouveau projet",
            createWithAi = "Créer avec l'IA",
            yourProjectsCount = { n -> "Vos projets ($n)" },
            cloudCountBadge = { n -> "$n dans le cloud" },
            emptyProjectsTitle = "Aucun projet pour l'instant",
            emptyProjectsDesc = "Appuyez sur Nouveau projet pour démarrer avec une timeline propre.",
            createFirst = "Créer le premier",
            renameProject = "Renommer le projet",
            projectNameLabel = "Nom",
            duplicate = "Dupliquer",
            delete = "Supprimer",
            rename = "Renommer",
            projectOptionsCd = "Options du projet",
            deleteProjectTitle = "Supprimer le projet ?",
            deleteProjectMessage = { n -> "Supprimer « $n » et son historique IA de cet appareil ?" },
            copySuffix = "copie"
        ),
        settings = en.settings.copy(
            settingsTitle = "Paramètres",
            appearanceSection = "Apparence & Interface",
            themeModeLabel = "Mode de thème",
            themeModes = listOf("Système", "Sombre", "Clair"),
            colorPaletteLabel = "Palette de couleurs",
            studioLanguageLabel = "Langue de l'application",
            aiCopilotProvidersSection = "Copilote IA & Discussions",
            activeModelPrefix = { m -> "Modèle actif : $m" },
            configureAiProviders = "Configurer les fournisseurs IA",
            gpuPreviewPerfSection = "Aperçu & Moteur GPU",
            internalPreviewRes = "Résolution interne de l'aperçu",
            resLight480 = "480p Rapide", resHd720 = "720p HD", resSharp1080 = "1080p Net",
            limitPreview30Fps = "Limiter l'aperçu à 30 fps",
            limitPreview30FpsSub = "Économise la batterie sans affecter l'export 60 fps",
            tactileUiSounds = "Sons tactiles",
            tactileUiSoundsSub = "Retour sonore lors des réglages et sur la timeline",
            storageCacheSection = "Stockage & Maintenance",
            tempCache = "Cache temporaire",
            tempCacheSub = "Fichiers temporaires d'aperçu et d'export",
            clearTempCache = "Vider le cache temporaire",
            cacheFreedToast = { sz -> "$sz de cache libérés" },
            cacheAlreadyClean = "Le cache est déjà vide",
            engineAboutSection = "À propos & Moteur graphique",
            sendFeedback = "Envoyer un avis",
            noEmailApp = "Aucune application e-mail disponible.",
            searchPlaceholder = "Rechercher un paramètre…",
            noSearchResults = "Aucun paramètre trouvé.",
            showFloatingAiBtn = "Bouton flottant IA",
            showFloatingAiBtnSub = "Afficher le raccourci IA déplaçable sur l'application",
            resetAiBtnPos = "Réinitialiser la position du bouton IA",
            resetAiBtnPosDone = "Bouton IA replacé par défaut",
            newProjectDefaultsSection = "Paramètres de nouveau projet",
            defaultRatioLabel = "Format par défaut",
            defaultStyleLabel = "Style de visualiseur par défaut",
            defaultPaletteLabel = "Palette par défaut",
            defaultGlowLabel = "Lueur activée par défaut",
            defaultGlowSub = "Appliquer un halo lumineux aux nouveaux projets",
            defaultParticlesLabel = "Particules activées par défaut",
            defaultParticlesSub = "Démarrer avec des particules réactives au rythme",
            defaultTimelineZoomLabel = "Zoom initial de la timeline",
            keepScreenOnLabel = "Garder l'écran allumé",
            keepScreenOnSub = "Empêcher la veille pendant l'édition ou l'export",
            autoPlayOpenLabel = "Lecture auto à l'ouverture",
            autoPlayOpenSub = "Lancer l'audio automatiquement à l'ouverture du projet",
            exportDefaultsSection = "Export par défaut",
            defaultExportQualityLabel = "Résolution d'export par défaut",
            defaultExportFpsLabel = "Images par seconde par défaut",
            experienceSafetySection = "Expérience & Sécurité",
            hapticFeedbackLabel = "Retour haptique",
            hapticFeedbackSub = "Vibrations subtiles sur la timeline et les contrôles",
            confirmDeleteLabel = "Confirmer avant suppression",
            confirmDeleteSub = "Demander confirmation avant de supprimer un projet",
            autoCloudSyncLabel = "Sauvegarde cloud auto",
            autoCloudSyncSub = "Sauvegarder automatiquement à la fermeture de l'éditeur",
            aiChatsStorageLabel = "Discussions IA enregistrées",
            aiChatsStorageSub = { n -> "$n conversations enregistrées" },
            clearAiChats = "Effacer tous les chats IA",
            clearAiChatsTitle = "Effacer tout l'historique IA ?",
            clearAiChatsMsg = "Supprime toutes les conversations IA de tous les projets.",
            aiChatsClearedToast = { sz -> "$sz d'historique IA effacés" },
            projectsStorageLabel = "Projets et médias locaux",
            projectsStorageSub = { n -> "$n projets sur cet appareil" },
            copyDiagnostics = "Copier le diagnostic GPU",
            diagnosticsCopied = "Diagnostic copié",
            resetAllSettings = "Réinitialiser les préférences",
            resetAllSettingsTitle = "Réinitialiser toutes les préférences ?",
            resetAllSettingsMsg = "Restaure les réglages par défaut sans supprimer vos projets.",
            settingsResetToast = "Préférences réinitialisées",
            versionBuildLabel = { v, c -> "Version $v (build $c)" },
            chooseLanguageTitle = "Choisir la langue",
            searchLanguagesPlaceholder = "Rechercher une langue…",
            changeLanguageAction = "Changer"
        ),
        profile = en.profile.copy(
            profileTitle = "Profil", defaultCreatorName = "Créateur Zenvu",
            verifiedCloudSyncChip = "Google Cloud Sync Actif",
            localOnlyModeChip = "Studio local · Hors ligne",
            statLocalProjects = "Locaux", statCloudBackups = "Cloud",
            statSyncStatus = "Sync", statSyncedOn = "En ligne", statOfflineOnly = "Appareil",
            googleCloudSection = "Compte Google & Cloud (Optionnel)",
            signInWithGoogle = "Se connecter avec Google", connecting = "Connexion…",
            syncNow = "Synchroniser", syncing = "Envoi…", signOut = "Déconnexion",
            restore = "Restaurer", creatorIdentitySection = "Identité du créateur",
            displayNameLabel = "Nom affiché", bioLabel = "Bio", saveChanges = "Enregistrer",
            profileUpdatedToast = "Profil mis à jour", devicePrivacySection = "ID appareil & Confidentialité",
            localStudioIdLabel = "ID local du studio", idCopiedToast = "ID copié",
            tabAccount = "Compte", tabCloud = "Cloud", tabData = "Données & Vie privée",
            statTotalTime = "Durée", statAiChats = "Chats IA", insightsSection = "Aperçu du studio",
            favoriteStyleLabel = "Style favori", favoriteRatioLabel = "Format le plus utilisé",
            autoSyncToggleTitle = "Sauvegarde auto", manageStorageInSettings = "Ouvrir Paramètres & Stockage"
        ),
        editor = en.editor.copy(
            defaultProjectName = "Projet Zenvu", exportBtn = "Exporter",
            aiFabIdle = "IA", aiFabThinking = "Édition…",
            dockTools = listOf("Audio", "Style", "Effets", "Texte", "Fond", "Logo", "Format"),
            timelineAddAudio = "+ Ajouter un audio", timelineAddEffect = "+ Ajouter un effet",
            timelineAddText = "+ Ajouter un texte", timelineBgLabel = "Fond", timelineBrandLabel = "Filigrane",
            undoCd = "Annuler", redoCd = "Rétablir", splitLabel = "Couper"
        ),
        sheets = en.sheets.copy(
            audioPickerTitle = "Choisir un audio", exportTitle = "Exporter la vidéo",
            exportingTitle = "Export en cours…", cancelExport = "Annuler l'export",
            shareVideo = "Partager la vidéo", done = "Terminé", startMp4Export = "Exporter en MP4"
        ),
        ai = en.ai.copy(
            aiCopilotTitle = "Copilote Zenvu IA", aiPromptPlaceholder = "Demandez un style, effet, texte…",
            stopAi = "Arrêter", sendCd = "Envoyer"
        ),
        panel = en.panel.copy(
            noneLabel = "Aucun", enterTextPlaceholder = "Saisir le texte",
            searchEffectsPlaceholder = "Rechercher des effets", searchStylesPlaceholder = "Rechercher des styles",
            searchFontsPlaceholder = "Rechercher des polices",
            textTabs = listOf("Modèles", "Polices", "Styles", "Effets", "Animations"),
            chatHistoryTitle = "Historique des chats", newChatLabel = "Nouveau chat"
        )
    )
}

internal fun buildGermanStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "de",
        common = CommonStrings(
            back = "Zurück", save = "Speichern", cancel = "Abbrechen",
            close = "Schließen", ok = "OK", remove = "Entfernen", active = "Aktiv", now = "Jetzt"
        ),
        home = en.home.copy(
            heroKicker = "GPU STUDIO · OPENGL ES 3.0",
            heroTitle = "Loslegen",
            newProject = "Neues Projekt",
            createWithAi = "Mit KI erstellen",
            yourProjectsCount = { n -> "Deine Projekte ($n)" },
            cloudCountBadge = { n -> "$n in der Cloud" },
            emptyProjectsTitle = "Noch keine Projekte",
            emptyProjectsDesc = "Tippe auf Neues Projekt, um mit einer leeren Timeline zu starten.",
            createFirst = "Erstes erstellen",
            renameProject = "Projekt umbenennen",
            projectNameLabel = "Name",
            duplicate = "Duplizieren",
            delete = "Löschen",
            rename = "Umbenennen",
            projectOptionsCd = "Projektoptionen",
            deleteProjectTitle = "Projekt löschen?",
            deleteProjectMessage = { n -> "„$n“ und den KI-Chatverlauf von diesem Gerät entfernen?" },
            copySuffix = "Kopie"
        ),
        settings = en.settings.copy(
            settingsTitle = "Einstellungen",
            appearanceSection = "Design & Oberfläche",
            themeModeLabel = "Designmodus",
            themeModes = listOf("System", "Dunkel", "Hell"),
            colorPaletteLabel = "Farbpalette",
            studioLanguageLabel = "App-Sprache",
            aiCopilotProvidersSection = "KI-Copilot & Chats",
            activeModelPrefix = { m -> "Aktives Modell: $m" },
            configureAiProviders = "KI-Anbieter konfigurieren",
            gpuPreviewPerfSection = "Vorschau & GPU-Engine",
            internalPreviewRes = "Interne Vorschau-Auflösung",
            resLight480 = "480p Schnell", resHd720 = "720p HD", resSharp1080 = "1080p Scharf",
            limitPreview30Fps = "Vorschau auf 30 fps begrenzen",
            limitPreview30FpsSub = "Spart Akku ohne Einfluss auf den 60-fps-Export",
            tactileUiSounds = "UI-Sounds",
            tactileUiSoundsSub = "Akustisches Feedback in der Timeline",
            storageCacheSection = "Speicher & Wartung",
            tempCache = "Temporärer Cache",
            tempCacheSub = "Temporäre Vorschau- und Exportdateien",
            clearTempCache = "Cache leeren",
            cacheFreedToast = { sz -> "$sz Cache freigegeben" },
            cacheAlreadyClean = "Cache ist bereits leer",
            engineAboutSection = "Über & Grafik-Engine",
            sendFeedback = "Feedback senden",
            noEmailApp = "Keine E-Mail-App verfügbar.",
            searchPlaceholder = "Einstellungen suchen…",
            noSearchResults = "Keine passenden Einstellungen gefunden.",
            showFloatingAiBtn = "Schwebender KI-Button",
            showFloatingAiBtnSub = "Verschiebbare KI-Verknüpfung anzeigen",
            resetAiBtnPos = "KI-Button-Position zurücksetzen",
            resetAiBtnPosDone = "KI-Button auf Standardposition zurückgesetzt",
            newProjectDefaultsSection = "Standardwerte für neue Projekte",
            defaultRatioLabel = "Standard-Seitenverhältnis",
            defaultStyleLabel = "Standard-Visualizer-Stil",
            defaultPaletteLabel = "Standard-Farbpalette",
            defaultGlowLabel = "Glow standardmäßig an",
            defaultGlowSub = "Leuchteffekt für neue leere Projekte aktivieren",
            defaultParticlesLabel = "Partikel standardmäßig an",
            defaultParticlesSub = "Neue Projekte mit Beat-Partikeln starten",
            defaultTimelineZoomLabel = "Standard-Timeline-Zoom",
            keepScreenOnLabel = "Bildschirm im Editor anlassen",
            keepScreenOnSub = "Verhindert Ausschalten beim Bearbeiten oder Exportieren",
            autoPlayOpenLabel = "Auto-Play beim Öffnen",
            autoPlayOpenSub = "Audio beim Öffnen automatisch abspielen",
            exportDefaultsSection = "Export-Standards",
            defaultExportQualityLabel = "Standard-Exportauflösung",
            defaultExportFpsLabel = "Standard-Bildrate",
            experienceSafetySection = "Erlebnis & Sicherheit",
            hapticFeedbackLabel = "Haptisches Feedback",
            hapticFeedbackSub = "Sanfte Vibration bei Timeline-Aktionen",
            confirmDeleteLabel = "Vor dem Löschen bestätigen",
            confirmDeleteSub = "Bestätigung vor dem Entfernen eines Projekts anfordern",
            autoCloudSyncLabel = "Auto-Cloud-Backup",
            autoCloudSyncSub = "Projekte beim Schließen automatisch sichern",
            aiChatsStorageLabel = "Gespeicherte KI-Chats",
            aiChatsStorageSub = { n -> "$n gespeicherte Unterhaltungen" },
            clearAiChats = "Alle KI-Chats löschen",
            clearAiChatsTitle = "Gesamten KI-Verlauf löschen?",
            clearAiChatsMsg = "Löscht alle gespeicherten KI-Unterhaltungen aller Projekte.",
            aiChatsClearedToast = { sz -> "$sz KI-Verlauf gelöscht" },
            projectsStorageLabel = "Lokale Projekte & Medien",
            projectsStorageSub = { n -> "$n Projekte auf dem Gerät" },
            copyDiagnostics = "GPU-Diagnose kopieren",
            diagnosticsCopied = "Diagnose kopiert",
            resetAllSettings = "Einstellungen zurücksetzen",
            resetAllSettingsTitle = "Alle Einstellungen zurücksetzen?",
            resetAllSettingsMsg = "Setzt alle Standardwerte zurück. Projekte bleiben erhalten.",
            settingsResetToast = "Einstellungen zurückgesetzt",
            versionBuildLabel = { v, c -> "Version $v (Build $c)" },
            chooseLanguageTitle = "Sprache wählen",
            searchLanguagesPlaceholder = "Sprache suchen…",
            changeLanguageAction = "Ändern"
        ),
        profile = en.profile.copy(
            profileTitle = "Profil", defaultCreatorName = "Zenvu Creator",
            verifiedCloudSyncChip = "Google Cloud Sync aktiv",
            localOnlyModeChip = "Lokales Studio · Offline",
            statLocalProjects = "Lokal", statCloudBackups = "Cloud",
            statSyncStatus = "Sync", statSyncedOn = "Online", statOfflineOnly = "Gerät",
            signInWithGoogle = "Mit Google anmelden", connecting = "Verbinde…",
            syncNow = "Synchronisieren", syncing = "Lädt hoch…", signOut = "Abmelden",
            restore = "Wiederherstellen", creatorIdentitySection = "Creator-Identität",
            displayNameLabel = "Anzeigename", bioLabel = "Bio", saveChanges = "Speichern",
            profileUpdatedToast = "Profil aktualisiert", tabAccount = "Konto",
            tabCloud = "Cloud", tabData = "Daten & Datenschutz",
            statTotalTime = "Dauer", statAiChats = "KI-Chats", insightsSection = "Studio-Einblicke",
            favoriteStyleLabel = "Top-Stil", favoriteRatioLabel = "Häufigstes Format",
            autoSyncToggleTitle = "Automatisches Backup", manageStorageInSettings = "Einstellungen öffnen"
        ),
        editor = en.editor.copy(
            defaultProjectName = "Zenvu-Projekt", exportBtn = "Exportieren",
            aiFabIdle = "KI", aiFabThinking = "Bearbeitet…",
            dockTools = listOf("Audio", "Stil", "Effekte", "Text", "Hintergrund", "Logo", "Format"),
            timelineAddAudio = "+ Audio hinzufügen", timelineAddEffect = "+ Effekt hinzufügen",
            timelineAddText = "+ Text hinzufügen", undoCd = "Rückgängig", redoCd = "Wiederholen", splitLabel = "Teilen"
        ),
        sheets = en.sheets.copy(
            audioPickerTitle = "Audio wählen", exportTitle = "Video exportieren",
            exportingTitle = "Exportiert…", cancelExport = "Abbrechen",
            shareVideo = "Video teilen", done = "Fertig", startMp4Export = "MP4 exportieren"
        ),
        ai = en.ai.copy(
            aiCopilotTitle = "Zenvu KI-Copilot", aiPromptPlaceholder = "Frag nach Stil, Effekt, Text…",
            stopAi = "Stopp", sendCd = "Senden"
        ),
        panel = en.panel.copy(
            noneLabel = "Keine", enterTextPlaceholder = "Text eingeben",
            searchEffectsPlaceholder = "Effekte suchen", searchStylesPlaceholder = "Stile suchen",
            searchFontsPlaceholder = "Schriften suchen",
            textTabs = listOf("Vorlagen", "Schriften", "Stile", "Effekte", "Animationen"),
            chatHistoryTitle = "Chatverlauf", newChatLabel = "Neuer Chat"
        )
    )
}

internal fun buildItalianStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "it",
        common = CommonStrings(
            back = "Indietro", save = "Salva", cancel = "Annulla",
            close = "Chiudi", ok = "OK", remove = "Rimuovi", active = "Attivo", now = "Ora"
        ),
        home = en.home.copy(
            heroTitle = "Inizia a creare", newProject = "Nuovo progetto", createWithAi = "Crea con IA",
            yourProjectsCount = { n -> "I tuoi progetti ($n)" },
            cloudCountBadge = { n -> "$n nel cloud" },
            emptyProjectsTitle = "Nessun progetto ancora",
            emptyProjectsDesc = "Tocca Nuovo progetto per iniziare con una timeline pulita.",
            createFirst = "Crea il primo", renameProject = "Rinomina progetto",
            projectNameLabel = "Nome", duplicate = "Duplica", delete = "Elimina", rename = "Rinomina",
            deleteProjectTitle = "Eliminare il progetto?",
            deleteProjectMessage = { n -> "Rimuovere \"$n\" e la sua cronologia chat IA?" },
            copySuffix = "copia"
        ),
        settings = en.settings.copy(
            settingsTitle = "Impostazioni", appearanceSection = "Aspetto & Interfaccia",
            themeModeLabel = "Tema", themeModes = listOf("Sistema", "Scuro", "Chiaro"),
            colorPaletteLabel = "Palette colori", studioLanguageLabel = "Lingua app",
            aiCopilotProvidersSection = "Copilota IA & Chat",
            configureAiProviders = "Configura provider IA",
            gpuPreviewPerfSection = "Anteprima & Motore GPU",
            internalPreviewRes = "Risoluzione anteprima",
            limitPreview30Fps = "Limita anteprima a 30 fps",
            tactileUiSounds = "Suoni interfaccia", storageCacheSection = "Archiviazione & Cache",
            clearTempCache = "Svuota cache", cacheAlreadyClean = "Cache già vuota",
            engineAboutSection = "Info & Motore Grafico", sendFeedback = "Invia feedback",
            searchPlaceholder = "Cerca impostazioni…", noSearchResults = "Nessun risultato.",
            showFloatingAiBtn = "Pulsante mobile IA", resetAiBtnPos = "Reimposta posizione IA",
            newProjectDefaultsSection = "Predefiniti nuovo progetto",
            defaultRatioLabel = "Formato predefinito", defaultStyleLabel = "Stile predefinito",
            defaultPaletteLabel = "Palette predefinita", exportDefaultsSection = "Esportazione predefinita",
            experienceSafetySection = "Esperienza & Sicurezza",
            hapticFeedbackLabel = "Feedback aptico", confirmDeleteLabel = "Conferma eliminazione",
            autoCloudSyncLabel = "Backup cloud automatico", clearAiChats = "Cancella tutte le chat IA",
            copyDiagnostics = "Copia diagnostica GPU", resetAllSettings = "Ripristina predefiniti",
            chooseLanguageTitle = "Scegli lingua", searchLanguagesPlaceholder = "Cerca lingua…",
            changeLanguageAction = "Cambia"
        ),
        profile = en.profile.copy(
            profileTitle = "Profilo", signInWithGoogle = "Accedi con Google",
            syncNow = "Sincronizza", signOut = "Esci", restore = "Ripristina",
            saveChanges = "Salva modifiche", tabAccount = "Account",
            tabCloud = "Cloud", tabData = "Dati & Privacy",
            statTotalTime = "Durata", statAiChats = "Chat IA", insightsSection = "Statistiche Studio",
            manageStorageInSettings = "Apri Impostazioni"
        ),
        editor = en.editor.copy(
            exportBtn = "Esporta", aiFabIdle = "IA",
            dockTools = listOf("Audio", "Stile", "Effetti", "Testo", "Sfondo", "Logo", "Formato"),
            timelineAddAudio = "+ Aggiungi audio", timelineAddEffect = "+ Aggiungi effetto",
            timelineAddText = "+ Aggiungi testo", undoCd = "Annulla", redoCd = "Ripristina", splitLabel = "Dividi"
        ),
        sheets = en.sheets.copy(
            audioPickerTitle = "Scegli audio", exportTitle = "Esporta video",
            shareVideo = "Condividi", done = "Fatto", startMp4Export = "Esporta MP4"
        ),
        ai = en.ai.copy(aiCopilotTitle = "Copilota Zenvu IA", stopAi = "Ferma", sendCd = "Invia"),
        panel = en.panel.copy(
            noneLabel = "Nessuno", enterTextPlaceholder = "Inserisci testo",
            chatHistoryTitle = "Cronologia chat", newChatLabel = "Nuova chat"
        )
    )
}

internal fun buildDutchStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "nl",
        common = CommonStrings(
            back = "Terug", save = "Opslaan", cancel = "Annuleren",
            close = "Sluiten", ok = "OK", remove = "Verwijderen", active = "Actief", now = "Nu"
        ),
        home = en.home.copy(
            heroTitle = "Begin met maken", newProject = "Nieuw project", createWithAi = "Maak met AI",
            yourProjectsCount = { n -> "Jouw projecten ($n)" },
            duplicate = "Dupliceren", delete = "Verwijderen", rename = "Hernoemen",
            deleteProjectTitle = "Project verwijderen?",
            copySuffix = "kopie"
        ),
        settings = en.settings.copy(
            settingsTitle = "Instellingen", appearanceSection = "Uiterlijk & Interface",
            themeModeLabel = "Thema", themeModes = listOf("Systeem", "Donker", "Licht"),
            colorPaletteLabel = "Kleurenpalet", studioLanguageLabel = "App-taal",
            aiCopilotProvidersSection = "AI-Copilot & Chats",
            gpuPreviewPerfSection = "Preview & GPU-engine",
            storageCacheSection = "Opslag & Cache", clearTempCache = "Cache wissen",
            engineAboutSection = "Over & Grafische Engine", sendFeedback = "Feedback sturen",
            searchPlaceholder = "Zoek instellingen…", noSearchResults = "Geen resultaten.",
            showFloatingAiBtn = "Zwevende AI-knop", resetAiBtnPos = "AI-knop resetten",
            newProjectDefaultsSection = "Standaarden nieuw project",
            exportDefaultsSection = "Exportstandaarden", experienceSafetySection = "Ervaring & Veiligheid",
            chooseLanguageTitle = "Kies taal", searchLanguagesPlaceholder = "Zoek taal…",
            changeLanguageAction = "Wijzigen"
        ),
        profile = en.profile.copy(
            profileTitle = "Profiel", signInWithGoogle = "Inloggen met Google",
            syncNow = "Synchroniseren", signOut = "Uitloggen", restore = "Herstellen",
            tabAccount = "Account", tabCloud = "Cloud", tabData = "Gegevens & Privacy"
        ),
        editor = en.editor.copy(
            exportBtn = "Exporteren",
            dockTools = listOf("Audio", "Stijl", "Effecten", "Tekst", "Achtergrond", "Logo", "Formaat"),
            undoCd = "Ongedaan maken", redoCd = "Opnieuw", splitLabel = "Splitsen"
        ),
        ai = en.ai.copy(stopAi = "Stop", sendCd = "Verzenden")
    )
}

internal fun buildTurkishStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "tr",
        common = CommonStrings(
            back = "Geri", save = "Kaydet", cancel = "İptal",
            close = "Kapat", ok = "Tamam", remove = "Kaldır", active = "Etkin", now = "Şimdi"
        ),
        home = en.home.copy(
            heroTitle = "Oluşturmaya başla", newProject = "Yeni proje", createWithAi = "Yapay zeka ile oluştur",
            yourProjectsCount = { n -> "Projelerin ($n)" },
            duplicate = "Çoğalt", delete = "Sil", rename = "Yeniden adlandır",
            deleteProjectTitle = "Proje silinsin mi?",
            copySuffix = "kopya"
        ),
        settings = en.settings.copy(
            settingsTitle = "Ayarlar", appearanceSection = "Görünüm & Arayüz",
            themeModeLabel = "Tema modu", themeModes = listOf("Sistem", "Koyu", "Açık"),
            colorPaletteLabel = "Renk paleti", studioLanguageLabel = "Uygulama dili",
            aiCopilotProvidersSection = "YZ Asistan & Sohbetler",
            configureAiProviders = "YZ sağlayıcılarını yapılandır",
            gpuPreviewPerfSection = "Önizleme & GPU Motoru",
            storageCacheSection = "Depolama & Önbellek", clearTempCache = "Önbelleği temizle",
            engineAboutSection = "Hakkında & Grafik Motoru", sendFeedback = "Geri bildirim gönder",
            searchPlaceholder = "Ayarlarda ara…", noSearchResults = "Sonuç bulunamadı.",
            showFloatingAiBtn = "Yüzen YZ düğmesi", resetAiBtnPos = "YZ düğmesi konumunu sıfırla",
            newProjectDefaultsSection = "Yeni Proje Varsayılanları",
            exportDefaultsSection = "Dışa Aktarma Varsayılanları",
            experienceSafetySection = "Deneyim & Güvenlik",
            clearAiChats = "Tüm YZ sohbetlerini temizle",
            resetAllSettings = "Tercihleri sıfırla",
            chooseLanguageTitle = "Dil seç", searchLanguagesPlaceholder = "Dil ara…",
            changeLanguageAction = "Değiştir"
        ),
        profile = en.profile.copy(
            profileTitle = "Profil", signInWithGoogle = "Google ile giriş yap",
            syncNow = "Şimdi eşitle", signOut = "Çıkış yap", restore = "Geri yükle",
            saveChanges = "Kaydet", tabAccount = "Hesap", tabCloud = "Bulut", tabData = "Veri & Gizlilik"
        ),
        editor = en.editor.copy(
            exportBtn = "Dışa Aktar", aiFabIdle = "YZ",
            dockTools = listOf("Ses", "Stil", "Efekt", "Metin", "Arka Plan", "Logo", "Biçim"),
            undoCd = "Geri al", redoCd = "Yinele", splitLabel = "Böl"
        ),
        ai = en.ai.copy(aiCopilotTitle = "Zenvu YZ Asistan", stopAi = "Durdur", sendCd = "Gönder")
    )
}
