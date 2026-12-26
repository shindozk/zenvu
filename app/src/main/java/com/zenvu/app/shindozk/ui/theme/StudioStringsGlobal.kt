package com.zenvu.app.shindozk.ui.theme

/**
 * Global language packs (Japanese, Korean, Simplified Chinese, Russian, Arabic [RTL],
 * Hindi, Indonesian) built on top of [EnglishStrings] so every key stays complete.
 */
internal fun buildJapaneseStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "ja",
        common = CommonStrings(
            back = "戻る", save = "保存", cancel = "キャンセル",
            close = "閉じる", ok = "OK", remove = "削除", active = "有効", now = "今"
        ),
        home = en.home.copy(
            heroTitle = "作成を始める", newProject = "新規プロジェクト", createWithAi = "AIで作成",
            yourProjectsCount = { n -> "プロジェクト ($n)" },
            cloudCountBadge = { n -> "クラウド $n" },
            emptyProjectsTitle = "プロジェクトがありません",
            emptyProjectsDesc = "新規プロジェクトをタップして始めましょう。",
            createFirst = "最初のプロジェクトを作成",
            renameProject = "名前を変更", projectNameLabel = "プロジェクト名",
            duplicate = "複製", delete = "削除", rename = "名前変更",
            deleteProjectTitle = "プロジェクトを削除しますか？",
            copySuffix = "コピー"
        ),
        settings = en.settings.copy(
            settingsTitle = "設定", appearanceSection = "外観とインターフェース",
            themeModeLabel = "テーマモード", themeModes = listOf("システム", "ダーク", "ライト"),
            colorPaletteLabel = "カラーパレット", studioLanguageLabel = "アプリの言語",
            aiCopilotProvidersSection = "AIコパイロット & チャット",
            configureAiProviders = "AIプロバイダー設定",
            gpuPreviewPerfSection = "プレビュー & GPUエンジン",
            internalPreviewRes = "プレビュー解像度",
            limitPreview30Fps = "プレビューを30fpsに制限",
            tactileUiSounds = "操作サウンド", storageCacheSection = "ストレージ & キャッシュ",
            tempCache = "一時キャッシュ", clearTempCache = "キャッシュを削除",
            engineAboutSection = "概要 & グラフィックエンジン", sendFeedback = "フィードバック送信",
            searchPlaceholder = "設定を検索…", noSearchResults = "一致する設定がありません。",
            showFloatingAiBtn = "フローティングAIボタン", resetAiBtnPos = "AIボタン位置をリセット",
            newProjectDefaultsSection = "新規プロジェクト既定値",
            exportDefaultsSection = "書き出し既定値", experienceSafetySection = "操作性 & 安全性",
            clearAiChats = "AIチャット履歴を全削除", resetAllSettings = "設定を初期化",
            chooseLanguageTitle = "言語を選択", searchLanguagesPlaceholder = "言語を検索…",
            changeLanguageAction = "変更"
        ),
        profile = en.profile.copy(
            profileTitle = "プロフィール", signInWithGoogle = "Googleでログイン",
            syncNow = "今すぐ同期", signOut = "ログアウト", restore = "復元",
            saveChanges = "変更を保存", tabAccount = "アカウント", tabCloud = "クラウド",
            tabData = "データ & プライバシー", statTotalTime = "合計時間", statAiChats = "AIチャット",
            insightsSection = "スタジオ統計", manageStorageInSettings = "設定とストレージを開く"
        ),
        editor = en.editor.copy(
            exportBtn = "書き出し", aiFabIdle = "AI",
            dockTools = listOf("音声", "スタイル", "エフェクト", "テキスト", "背景", "ロゴ", "形式"),
            timelineAddAudio = "+ 音声を追加", timelineAddEffect = "+ エフェクトを追加",
            timelineAddText = "+ テキストを追加", undoCd = "元に戻す", redoCd = "やり直す", splitLabel = "分割"
        ),
        sheets = en.sheets.copy(
            audioPickerTitle = "音声を選択", exportTitle = "動画を書き出し",
            done = "完了", shareVideo = "共有", startMp4Export = "MP4書き出し"
        ),
        ai = en.ai.copy(aiCopilotTitle = "Zenvu AIコパイロット", stopAi = "停止", sendCd = "送信"),
        panel = en.panel.copy(
            noneLabel = "なし", enterTextPlaceholder = "テキストを入力",
            chatHistoryTitle = "チャット履歴", newChatLabel = "新規チャット"
        )
    )
}

internal fun buildKoreanStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "ko",
        common = CommonStrings(
            back = "뒤로", save = "저장", cancel = "취소",
            close = "닫기", ok = "확인", remove = "제거", active = "활성", now = "방금"
        ),
        home = en.home.copy(
            heroTitle = "만들기 시작", newProject = "새 프로젝트", createWithAi = "AI로 만들기",
            yourProjectsCount = { n -> "내 프로젝트 ($n)" },
            duplicate = "복제", delete = "삭제", rename = "이름 변경",
            deleteProjectTitle = "프로젝트를 삭제할까요?",
            copySuffix = "사본"
        ),
        settings = en.settings.copy(
            settingsTitle = "설정", appearanceSection = "테마 및 인터페이스",
            themeModeLabel = "테마 모드", themeModes = listOf("시스템", "다크", "라이트"),
            colorPaletteLabel = "색상 팔레트", studioLanguageLabel = "앱 언어",
            aiCopilotProvidersSection = "AI 코파일럿 & 채팅",
            configureAiProviders = "AI 제공자 설정",
            gpuPreviewPerfSection = "미리보기 & GPU 엔진",
            storageCacheSection = "저장소 & 캐시", clearTempCache = "캐시 지우기",
            engineAboutSection = "정보 & 그래픽 엔진", sendFeedback = "피드백 보내기",
            searchPlaceholder = "설정 검색…", noSearchResults = "검색 결과가 없습니다.",
            showFloatingAiBtn = "플로팅 AI 버튼", resetAiBtnPos = "AI 버튼 위치 초기화",
            newProjectDefaultsSection = "새 프로젝트 기본값",
            exportDefaultsSection = "내보내기 기본값", experienceSafetySection = "환경 & 안전",
            clearAiChats = "모든 AI 채팅 삭제", resetAllSettings = "설정 초기화",
            chooseLanguageTitle = "언어 선택", searchLanguagesPlaceholder = "언어 검색…",
            changeLanguageAction = "변경"
        ),
        profile = en.profile.copy(
            profileTitle = "프로필", signInWithGoogle = "Google로 로그인",
            syncNow = "동기화", signOut = "로그아웃", restore = "복원",
            saveChanges = "변경사항 저장", tabAccount = "계정", tabCloud = "클라우드",
            tabData = "데이터 & 개인정보", statTotalTime = "총 시간", statAiChats = "AI 채팅"
        ),
        editor = en.editor.copy(
            exportBtn = "내보내기", aiFabIdle = "AI",
            dockTools = listOf("오디오", "스타일", "효과", "텍스트", "배경", "로고", "비율"),
            undoCd = "실행 취소", redoCd = "다시 실행", splitLabel = "분할"
        ),
        ai = en.ai.copy(aiCopilotTitle = "Zenvu AI 코파일럿", stopAi = "중지", sendCd = "전송")
    )
}

internal fun buildChineseStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "zh",
        common = CommonStrings(
            back = "返回", save = "保存", cancel = "取消",
            close = "关闭", ok = "确定", remove = "移除", active = "已启用", now = "刚刚"
        ),
        home = en.home.copy(
            heroTitle = "开始创作", newProject = "新建项目", createWithAi = "AI 创作",
            yourProjectsCount = { n -> "我的项目 ($n)" },
            cloudCountBadge = { n -> "云端 $n" },
            emptyProjectsTitle = "暂无项目",
            emptyProjectsDesc = "点击新建项目，从干净的时间轴开始。",
            createFirst = "创建第一个", duplicate = "复制", delete = "删除", rename = "重命名",
            deleteProjectTitle = "删除项目？",
            copySuffix = "副本"
        ),
        settings = en.settings.copy(
            settingsTitle = "设置", appearanceSection = "外观与界面",
            themeModeLabel = "主题模式", themeModes = listOf("跟随系统", "深色", "浅色"),
            colorPaletteLabel = "配色方案", studioLanguageLabel = "应用语言",
            aiCopilotProvidersSection = "AI 助手与对话",
            configureAiProviders = "配置 AI 服务商",
            gpuPreviewPerfSection = "预览与 GPU 引擎",
            internalPreviewRes = "预览分辨率",
            limitPreview30Fps = "限制预览为 30 fps",
            tactileUiSounds = "界面音效", storageCacheSection = "存储与维护",
            tempCache = "临时缓存", clearTempCache = "清理缓存",
            engineAboutSection = "关于与图形引擎", sendFeedback = "发送反馈",
            searchPlaceholder = "搜索设置…", noSearchResults = "未找到匹配设置。",
            showFloatingAiBtn = "悬浮 AI 按钮", resetAiBtnPos = "重置 AI 按钮位置",
            newProjectDefaultsSection = "新项目默认值",
            exportDefaultsSection = "导出默认值", experienceSafetySection = "体验与安全",
            clearAiChats = "清空所有 AI 对话", resetAllSettings = "恢复默认设置",
            chooseLanguageTitle = "选择语言", searchLanguagesPlaceholder = "搜索语言…",
            changeLanguageAction = "更改"
        ),
        profile = en.profile.copy(
            profileTitle = "个人资料", signInWithGoogle = "使用 Google 登录",
            syncNow = "立即同步", signOut = "退出登录", restore = "恢复",
            saveChanges = "保存更改", tabAccount = "账户", tabCloud = "云端",
            tabData = "数据与隐私", statTotalTime = "总时长", statAiChats = "AI 对话",
            insightsSection = "工作室统计", manageStorageInSettings = "打开设置与存储"
        ),
        editor = en.editor.copy(
            exportBtn = "导出", aiFabIdle = "AI",
            dockTools = listOf("音频", "样式", "特效", "文字", "背景", "徽标", "画幅"),
            timelineAddAudio = "+ 添加音频", timelineAddEffect = "+ 添加特效",
            timelineAddText = "+ 添加文字", undoCd = "撤销", redoCd = "重做", splitLabel = "分割"
        ),
        sheets = en.sheets.copy(
            audioPickerTitle = "选择音频", exportTitle = "导出视频",
            done = "完成", shareVideo = "分享", startMp4Export = "导出 MP4"
        ),
        ai = en.ai.copy(aiCopilotTitle = "Zenvu AI 助手", stopAi = "停止", sendCd = "发送"),
        panel = en.panel.copy(
            noneLabel = "无", enterTextPlaceholder = "输入文字",
            chatHistoryTitle = "对话历史", newChatLabel = "新对话"
        )
    )
}

internal fun buildRussianStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "ru",
        common = CommonStrings(
            back = "Назад", save = "Сохранить", cancel = "Отмена",
            close = "Закрыть", ok = "OK", remove = "Удалить", active = "Активно", now = "Сейчас"
        ),
        home = en.home.copy(
            heroTitle = "Начать создание", newProject = "Новый проект", createWithAi = "Создать с ИИ",
            yourProjectsCount = { n -> "Ваши проекты ($n)" },
            duplicate = "Дублировать", delete = "Удалить", rename = "Переименовать",
            deleteProjectTitle = "Удалить проект?",
            copySuffix = "копия"
        ),
        settings = en.settings.copy(
            settingsTitle = "Настройки", appearanceSection = "Внешний вид и интерфейс",
            themeModeLabel = "Тема", themeModes = listOf("Система", "Тёмная", "Светлая"),
            colorPaletteLabel = "Цветовая палитра", studioLanguageLabel = "Язык приложения",
            aiCopilotProvidersSection = "ИИ-ассистент и чаты",
            configureAiProviders = "Настроить провайдеры ИИ",
            gpuPreviewPerfSection = "Предпросмотр и GPU",
            storageCacheSection = "Хранилище и кэш", clearTempCache = "Очистить кэш",
            engineAboutSection = "О приложении и GPU", sendFeedback = "Отправить отзыв",
            searchPlaceholder = "Поиск настроек…", noSearchResults = "Ничего не найдено.",
            showFloatingAiBtn = "Плавающая кнопка ИИ", resetAiBtnPos = "Сбросить позицию кнопки ИИ",
            newProjectDefaultsSection = "Параметры нового проекта",
            exportDefaultsSection = "Параметры экспорта", experienceSafetySection = "Удобство и защита",
            clearAiChats = "Очистить все чаты ИИ", resetAllSettings = "Сбросить настройки",
            chooseLanguageTitle = "Выберите язык", searchLanguagesPlaceholder = "Поиск языка…",
            changeLanguageAction = "Изменить"
        ),
        profile = en.profile.copy(
            profileTitle = "Профиль", signInWithGoogle = "Войти через Google",
            syncNow = "Синхронизировать", signOut = "Выйти", restore = "Восстановить",
            saveChanges = "Сохранить", tabAccount = "Аккаунт", tabCloud = "Облако",
            tabData = "Данные и приватность", statTotalTime = "Время", statAiChats = "Чаты ИИ"
        ),
        editor = en.editor.copy(
            exportBtn = "Экспорт", aiFabIdle = "ИИ",
            dockTools = listOf("Аудио", "Стиль", "Эффекты", "Текст", "Фон", "Лого", "Формат"),
            undoCd = "Отменить", redoCd = "Повторить", splitLabel = "Разделить"
        ),
        ai = en.ai.copy(aiCopilotTitle = "ИИ-ассистент Zenvu", stopAi = "Стоп", sendCd = "Отправить")
    )
}

internal fun buildArabicStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "ar",
        common = CommonStrings(
            back = "رجوع", save = "حفظ", cancel = "إلغاء",
            close = "إغلاق", ok = "موافق", remove = "إزالة", active = "نشط", now = "الآن"
        ),
        home = en.home.copy(
            heroTitle = "ابدأ الإنشاء", newProject = "مشروع جديد", createWithAi = "أنشئ بالذكاء الاصطناعي",
            yourProjectsCount = { n -> "مشاريعك ($n)" },
            duplicate = "نسخ", delete = "حذف", rename = "إعادة تسمية",
            deleteProjectTitle = "حذف المشروع؟",
            copySuffix = "نسخة"
        ),
        settings = en.settings.copy(
            settingsTitle = "الإعدادات", appearanceSection = "المظهر والواجهة",
            themeModeLabel = "وضع السمة", themeModes = listOf("النظام", "داكن", "فاتح"),
            colorPaletteLabel = "لوحة الألوان", studioLanguageLabel = "لغة التطبيق",
            aiCopilotProvidersSection = "مساعد الذكاء الاصطناعي والمحادثات",
            configureAiProviders = "إعداد مزودي الذكاء الاصطناعي",
            gpuPreviewPerfSection = "المعاينة ومحرك GPU",
            storageCacheSection = "التخزين والذاكرة المؤقتة", clearTempCache = "مسح الذاكرة المؤقتة",
            engineAboutSection = "حول التطبيق ومحرك الرسوميات", sendFeedback = "إرسال ملاحظات",
            searchPlaceholder = "ابحث في الإعدادات…", noSearchResults = "لا توجد نتائج.",
            showFloatingAiBtn = "زر الذكاء الاصطناعي العائم", resetAiBtnPos = "إعادة ضبط موضع الزر",
            newProjectDefaultsSection = "إعدادات المشروع الجديد",
            exportDefaultsSection = "إعدادات التصدير الافتراضية",
            experienceSafetySection = "التجربة والأمان",
            clearAiChats = "مسح جميع محادثات الذكاء الاصطناعي",
            resetAllSettings = "إعادة تعيين التفضيلات",
            chooseLanguageTitle = "اختر اللغة", searchLanguagesPlaceholder = "ابحث عن لغة…",
            changeLanguageAction = "تغيير"
        ),
        profile = en.profile.copy(
            profileTitle = "الملف الشخصي", signInWithGoogle = "تسجيل الدخول عبر Google",
            syncNow = "مزامنة الآن", signOut = "تسجيل الخروج", restore = "استعادة",
            saveChanges = "حفظ التغييرات", tabAccount = "الحساب", tabCloud = "السحابة",
            tabData = "البيانات والخصوصية", statTotalTime = "المدة", statAiChats = "محادثات IA"
        ),
        editor = en.editor.copy(
            exportBtn = "تصدير", aiFabIdle = "AI",
            dockTools = listOf("صوت", "نمط", "تأثيرات", "نص", "خلفية", "شعار", "تنسيق"),
            undoCd = "تراجع", redoCd = "إعادة", splitLabel = "تقسيم"
        ),
        ai = en.ai.copy(aiCopilotTitle = "مساعد Zenvu الذكي", stopAi = "إيقاف", sendCd = "إرسال")
    )
}

internal fun buildHindiStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "hi",
        common = CommonStrings(
            back = "वापस", save = "सहेजें", cancel = "रद्द करें",
            close = "बंद करें", ok = "ठीक है", remove = "हटाएँ", active = "सक्रिय", now = "अभी"
        ),
        home = en.home.copy(
            heroTitle = "बनाना शुरू करें", newProject = "नया प्रोजेक्ट", createWithAi = "AI से बनाएं",
            yourProjectsCount = { n -> "आपके प्रोजेक्ट ($n)" },
            duplicate = "डुप्लिकेट", delete = "हटाएं", rename = "नाम बदलें",
            deleteProjectTitle = "प्रोजेक्ट हटाएं?",
            copySuffix = "कॉपी"
        ),
        settings = en.settings.copy(
            settingsTitle = "सेटिंग्स", appearanceSection = "रूप और इंटरफ़ेस",
            themeModeLabel = "थीम मोड", themeModes = listOf("सिस्टम", "डार्क", "लाइट"),
            colorPaletteLabel = "रंग पैलेट", studioLanguageLabel = "ऐप भाषा",
            aiCopilotProvidersSection = "AI कोपायलट और चैट",
            configureAiProviders = "AI प्रदाता सेट करें",
            gpuPreviewPerfSection = "प्रीव्यू और GPU इंजन",
            storageCacheSection = "स्टोरेज और कैश", clearTempCache = "कैश साफ़ करें",
            engineAboutSection = "ऐप और ग्राफ़िक्स इंजन", sendFeedback = "फ़ीडबैक भेजें",
            searchPlaceholder = "सेटिंग्स खोजें…", noSearchResults = "कोई परिणाम नहीं मिला।",
            showFloatingAiBtn = "फ़्लोटिंग AI बटन", resetAiBtnPos = "AI बटन स्थिति रीसेट करें",
            newProjectDefaultsSection = "नए प्रोजेक्ट डिफ़ॉल्ट",
            exportDefaultsSection = "एक्सपोर्ट डिफ़ॉल्ट", experienceSafetySection = "अनुभव और सुरक्षा",
            clearAiChats = "सभी AI चैट साफ़ करें", resetAllSettings = "सेटिंग्स रीसेट करें",
            chooseLanguageTitle = "भाषा चुनें", searchLanguagesPlaceholder = "भाषा खोजें…",
            changeLanguageAction = "बदलें"
        ),
        profile = en.profile.copy(
            profileTitle = "प्रोफ़ाइल", signInWithGoogle = "Google से साइन इन करें",
            syncNow = "सिंक करें", signOut = "साइन आउट", restore = "पुनर्स्थापित करें",
            saveChanges = "सहेजें", tabAccount = "खाता", tabCloud = "क्लाउड",
            tabData = "डेटा और गोपनीयता"
        ),
        editor = en.editor.copy(
            exportBtn = "एक्सपोर्ट", aiFabIdle = "AI",
            dockTools = listOf("ऑडियो", "स्टाइल", "इफ़ेक्ट", "टेक्स्ट", "बैकग्राउंड", "लोगो", "फ़ॉर्मैट"),
            undoCd = "पूर्ववत करें", redoCd = "फिर से करें", splitLabel = "विभाजित करें"
        ),
        ai = en.ai.copy(aiCopilotTitle = "Zenvu AI कोपायलट", stopAi = "रोकें", sendCd = "भेजें")
    )
}

internal fun buildIndonesianStrings(): StudioStrings {
    val en = EnglishStrings
    return en.copy(
        code = "id",
        common = CommonStrings(
            back = "Kembali", save = "Simpan", cancel = "Batal",
            close = "Tutup", ok = "OK", remove = "Hapus", active = "Aktif", now = "Sekarang"
        ),
        home = en.home.copy(
            heroTitle = "Mulai berkreasi", newProject = "Proyek baru", createWithAi = "Buat dengan AI",
            yourProjectsCount = { n -> "Proyek Anda ($n)" },
            duplicate = "Duplikat", delete = "Hapus", rename = "Ubah nama",
            deleteProjectTitle = "Hapus proyek?",
            copySuffix = "salinan"
        ),
        settings = en.settings.copy(
            settingsTitle = "Pengaturan", appearanceSection = "Tampilan & Antarmuka",
            themeModeLabel = "Mode tema", themeModes = listOf("Sistem", "Gelap", "Terang"),
            colorPaletteLabel = "Palet warna", studioLanguageLabel = "Bahasa aplikasi",
            aiCopilotProvidersSection = "AI Copilot & Obrolan",
            configureAiProviders = "Atur penyedia AI",
            gpuPreviewPerfSection = "Pratinjau & Mesin GPU",
            storageCacheSection = "Penyimpanan & Cache", clearTempCache = "Bersihkan cache",
            engineAboutSection = "Tentang & Mesin Grafis", sendFeedback = "Kirim masukan",
            searchPlaceholder = "Cari pengaturan…", noSearchResults = "Tidak ada hasil.",
            showFloatingAiBtn = "Tombol AI melayang", resetAiBtnPos = "Atur ulang posisi tombol AI",
            newProjectDefaultsSection = "Default Proyek Baru",
            exportDefaultsSection = "Default Ekspor", experienceSafetySection = "Pengalaman & Keamanan",
            clearAiChats = "Hapus semua obrolan AI", resetAllSettings = "Reset preferensi",
            chooseLanguageTitle = "Pilih bahasa", searchLanguagesPlaceholder = "Cari bahasa…",
            changeLanguageAction = "Ubah"
        ),
        profile = en.profile.copy(
            profileTitle = "Profil", signInWithGoogle = "Masuk dengan Google",
            syncNow = "Sinkronkan", signOut = "Keluar", restore = "Pulihkan",
            saveChanges = "Simpan", tabAccount = "Akun", tabCloud = "Cloud",
            tabData = "Data & Privasi"
        ),
        editor = en.editor.copy(
            exportBtn = "Ekspor", aiFabIdle = "AI",
            dockTools = listOf("Audio", "Gaya", "Efek", "Teks", "Latar", "Logo", "Format"),
            undoCd = "Urungkan", redoCd = "Ulangi", splitLabel = "Bagi"
        ),
        ai = en.ai.copy(aiCopilotTitle = "Zenvu AI Copilot", stopAi = "Berhenti", sendCd = "Kirim")
    )
}
