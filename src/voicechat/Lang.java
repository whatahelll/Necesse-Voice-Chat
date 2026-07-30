package voicechat;

import java.util.HashMap;
import java.util.Map;

/**
 * Localization for the mod UI, following the client's game language
 * (necesse Localization.getCurrentLang().stringID). Falls back to English for
 * any language without a translation, and to the raw key if even English lacks it.
 */
public final class Lang {
    public static final String TITLE = "title";
    public static final String ENABLE = "enable";
    public static final String PTT_LABEL = "pttLabel";
    public static final String KEY_CURRENT = "keyCurrent"; // %s = key name
    public static final String KEY_PRESS = "keyPress";
    public static final String MIC = "mic";
    public static final String MIC_DEFAULT = "micDefault";
    public static final String BOOST = "boost";
    public static final String VOLUME = "volume";
    public static final String RANGE = "range";
    public static final String CLOSE = "close";
    public static final String HUD = "hud";
    public static final String CTRL_TALK = "ctrlTalk";
    public static final String CTRL_SETTINGS = "ctrlSettings";
    public static final String GLOBAL = "global";
    public static final String SHOW_ICON = "showIcon";
    public static final String OPEN_MIC = "openMic";
    public static final String THRESHOLD = "threshold";
    public static final String LEVEL = "level";      // %d = mic level percent
    public static final String SHOW_LIST = "showList";
    public static final String LIST_TITLE = "listTitle";
    public static final String TIP_MUTED = "tipMuted";
    public static final String TIP_VOLUME = "tipVolume";   // %d = per-player volume percent
    public static final String TIP_HINT = "tipHint";

    private static final Map<String, Map<String, String>> L = new HashMap<>();

    private Lang() {}

    private static void put(String code, String... kv) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        L.put(code, m);
    }

    /** Active language code, e.g. "en", "pt-BR", "es". English on any failure. */
    public static String code() {
        try {
            String id = necesse.engine.localization.Localization.getCurrentLang().stringID;
            return id == null ? "en" : id;
        } catch (Throwable t) {
            return "en";
        }
    }

    public static String t(String key) {
        Map<String, String> m = L.get(code());
        if (m != null && m.containsKey(key)) return m.get(key);
        return L.get("en").getOrDefault(key, key);
    }

    /** Every key the UI asks for. Kept in sync by the i18n gate test. */
    public static String[] keys() {
        return new String[] {
            TITLE, ENABLE, PTT_LABEL, KEY_CURRENT, KEY_PRESS, MIC, MIC_DEFAULT, BOOST,
            VOLUME, RANGE, CLOSE, HUD, CTRL_TALK, CTRL_SETTINGS, GLOBAL, SHOW_ICON,
            OPEN_MIC, THRESHOLD, LEVEL, SHOW_LIST, LIST_TITLE,
            TIP_MUTED, TIP_VOLUME, TIP_HINT
        };
    }

    /** Language codes that ship a translation table. For the i18n gate test. */
    public static java.util.Set<String> languages() {
        return java.util.Collections.unmodifiableSet(L.keySet());
    }

    /** Raw entry for one language, or null when missing. For the i18n gate test. */
    public static String raw(String lang, String key) {
        Map<String, String> m = L.get(lang);
        return m == null ? null : m.get(key);
    }

    static {
        put("en",
            TITLE, "Voice Chat - Settings",
            ENABLE, "Enable voice (transmit microphone)",
            PTT_LABEL, "Push-to-talk key:",
            KEY_CURRENT, "Current: %s   (click to change)",
            KEY_PRESS, "Press a key...",
            MIC, "Microphone:",
            MIC_DEFAULT, "System default",
            BOOST, "Microphone boost:",
            VOLUME, "Others' volume:",
            RANGE, "Speaking range in tiles (set by host):",
            CLOSE, "Close",
            HUD, "Voice",
            CTRL_TALK, "Voice Chat: Push to Talk",
            CTRL_SETTINGS, "Voice Chat: Open Settings",
            GLOBAL, "Global voice (host: no proximity)",
            SHOW_ICON, "Show speaking icon",
            OPEN_MIC, "Open mic (no push-to-talk)",
            THRESHOLD, "Open mic threshold (%):",
            LEVEL, "Mic level: %d%%",
            SHOW_LIST, "Show who is talking (HUD list)",
            LIST_TITLE, "Talking",
            TIP_MUTED, "Muted",
            TIP_VOLUME, "Volume: %d%%",
            TIP_HINT, "Click the icon to mute, the bar to set volume");

        put("pt-BR",
            TITLE, "Voz - Configurações",
            ENABLE, "Ativar voz (transmitir microfone)",
            PTT_LABEL, "Tecla de fala (push-to-talk):",
            KEY_CURRENT, "Atual: %s   (clique para trocar)",
            KEY_PRESS, "Pressione uma tecla...",
            MIC, "Microfone:",
            MIC_DEFAULT, "Padrão do sistema",
            BOOST, "Boost do microfone:",
            VOLUME, "Volume dos outros:",
            RANGE, "Alcance da fala em tiles (definido pelo host):",
            CLOSE, "Fechar",
            HUD, "Voz",
            CTRL_TALK, "Voz: Apertar para Falar",
            CTRL_SETTINGS, "Voz: Abrir Configurações",
            GLOBAL, "Voz global (host: sem proximidade)",
            SHOW_ICON, "Mostrar ícone de quem fala",
            OPEN_MIC, "Microfone livre (sem push-to-talk)",
            THRESHOLD, "Limiar do microfone livre (%):",
            LEVEL, "Nível do microfone: %d%%",
            SHOW_LIST, "Mostrar quem está falando (lista no HUD)",
            LIST_TITLE, "Falando",
            TIP_MUTED, "Mudo",
            TIP_VOLUME, "Volume: %d%%",
            TIP_HINT, "Clique no icone para mutar, na barra para o volume");

        put("es",
            TITLE, "Voz - Configuración",
            ENABLE, "Activar voz (transmitir micrófono)",
            PTT_LABEL, "Tecla para hablar (push-to-talk):",
            KEY_CURRENT, "Actual: %s   (clic para cambiar)",
            KEY_PRESS, "Pulsa una tecla...",
            MIC, "Micrófono:",
            MIC_DEFAULT, "Predeterminado del sistema",
            BOOST, "Amplificación del micrófono:",
            VOLUME, "Volumen de los demás:",
            RANGE, "Alcance de voz en casillas (definido por el host):",
            CLOSE, "Cerrar",
            HUD, "Voz",
            CTRL_TALK, "Voz: Pulsar para Hablar",
            CTRL_SETTINGS, "Voz: Abrir Configuración",
            GLOBAL, "Voz global (host: sin proximidad)",
            SHOW_ICON, "Mostrar icono al hablar",
            OPEN_MIC, "Micrófono abierto (sin push-to-talk)",
            THRESHOLD, "Umbral del micrófono abierto (%):",
            LEVEL, "Nivel del micrófono: %d%%",
            SHOW_LIST, "Mostrar quién habla (lista en el HUD)",
            LIST_TITLE, "Hablando",
            TIP_MUTED, "Silenciado",
            TIP_VOLUME, "Volumen: %d%%",
            TIP_HINT, "Clic en el icono para silenciar, en la barra para el volumen");

        put("fr",
            TITLE, "Voix - Paramètres",
            ENABLE, "Activer la voix (transmettre le micro)",
            PTT_LABEL, "Touche pour parler (push-to-talk) :",
            KEY_CURRENT, "Actuelle : %s   (cliquer pour changer)",
            KEY_PRESS, "Appuyez sur une touche...",
            MIC, "Microphone :",
            MIC_DEFAULT, "Périphérique par défaut",
            BOOST, "Amplification du micro :",
            VOLUME, "Volume des autres :",
            RANGE, "Portée de la voix en cases (définie par l'hôte) :",
            CLOSE, "Fermer",
            HUD, "Voix",
            CTRL_TALK, "Voix : Appuyer pour Parler",
            CTRL_SETTINGS, "Voix : Ouvrir les Paramètres",
            GLOBAL, "Voix globale (hôte : sans proximité)",
            SHOW_ICON, "Afficher l'icône de parole",
            OPEN_MIC, "Micro ouvert (sans push-to-talk)",
            THRESHOLD, "Seuil du micro ouvert (%) :",
            LEVEL, "Niveau du micro : %d%%",
            SHOW_LIST, "Afficher qui parle (liste ATH)",
            LIST_TITLE, "Parle",
            TIP_MUTED, "Muet",
            TIP_VOLUME, "Volume : %d%%",
            TIP_HINT, "Clic sur l icone pour couper, sur la barre pour le volume");

        put("de",
            TITLE, "Sprachchat - Einstellungen",
            ENABLE, "Sprache aktivieren (Mikrofon senden)",
            PTT_LABEL, "Sprechtaste (Push-to-Talk):",
            KEY_CURRENT, "Aktuell: %s   (zum Ändern klicken)",
            KEY_PRESS, "Taste drücken...",
            MIC, "Mikrofon:",
            MIC_DEFAULT, "Systemstandard",
            BOOST, "Mikrofon-Verstärkung:",
            VOLUME, "Lautstärke anderer:",
            RANGE, "Sprechreichweite in Feldern (vom Host festgelegt):",
            CLOSE, "Schließen",
            HUD, "Sprache",
            CTRL_TALK, "Sprachchat: Sprechen (Push-to-Talk)",
            CTRL_SETTINGS, "Sprachchat: Einstellungen öffnen",
            GLOBAL, "Globale Sprache (Host: ohne Nähe)",
            SHOW_ICON, "Sprechsymbol anzeigen",
            OPEN_MIC, "Offenes Mikrofon (ohne Push-to-Talk)",
            THRESHOLD, "Schwelle für offenes Mikrofon (%):",
            LEVEL, "Mikrofonpegel: %d%%",
            SHOW_LIST, "Anzeigen, wer spricht (HUD-Liste)",
            LIST_TITLE, "Spricht",
            TIP_MUTED, "Stumm",
            TIP_VOLUME, "Lautstarke: %d%%",
            TIP_HINT, "Symbol anklicken zum Stummschalten, Leiste fur die Lautstarke");

        put("it",
            TITLE, "Voce - Impostazioni",
            ENABLE, "Attiva voce (trasmetti microfono)",
            PTT_LABEL, "Tasto per parlare (push-to-talk):",
            KEY_CURRENT, "Attuale: %s   (clic per cambiare)",
            KEY_PRESS, "Premi un tasto...",
            MIC, "Microfono:",
            MIC_DEFAULT, "Predefinito di sistema",
            BOOST, "Amplificazione microfono:",
            VOLUME, "Volume degli altri:",
            RANGE, "Portata voce in caselle (impostata dall'host):",
            CLOSE, "Chiudi",
            HUD, "Voce",
            CTRL_TALK, "Voce: Premi per Parlare",
            CTRL_SETTINGS, "Voce: Apri Impostazioni",
            GLOBAL, "Voce globale (host: senza prossimità)",
            SHOW_ICON, "Mostra icona di chi parla",
            OPEN_MIC, "Microfono aperto (senza push-to-talk)",
            THRESHOLD, "Soglia del microfono aperto (%):",
            LEVEL, "Livello del microfono: %d%%",
            SHOW_LIST, "Mostra chi sta parlando (lista HUD)",
            LIST_TITLE, "Parla",
            TIP_MUTED, "Muto",
            TIP_VOLUME, "Volume: %d%%",
            TIP_HINT, "Clic sull icona per mutare, sulla barra per il volume");

        put("nl",
            TITLE, "Spraakchat - Instellingen",
            ENABLE, "Spraak inschakelen (microfoon verzenden)",
            PTT_LABEL, "Praattoets (push-to-talk):",
            KEY_CURRENT, "Huidig: %s   (klik om te wijzigen)",
            KEY_PRESS, "Druk op een toets...",
            MIC, "Microfoon:",
            MIC_DEFAULT, "Systeemstandaard",
            BOOST, "Microfoonversterking:",
            VOLUME, "Volume van anderen:",
            RANGE, "Spraakbereik in tegels (ingesteld door host):",
            CLOSE, "Sluiten",
            HUD, "Spraak",
            CTRL_TALK, "Spraak: Druk om te Praten",
            CTRL_SETTINGS, "Spraak: Instellingen openen",
            GLOBAL, "Globale spraak (host: geen nabijheid)",
            SHOW_ICON, "Spreekpictogram tonen",
            OPEN_MIC, "Open microfoon (zonder push-to-talk)",
            THRESHOLD, "Drempel open microfoon (%):",
            LEVEL, "Microfoonniveau: %d%%",
            SHOW_LIST, "Toon wie er praat (HUD-lijst)",
            LIST_TITLE, "Praat",
            TIP_MUTED, "Gedempt",
            TIP_VOLUME, "Volume: %d%%",
            TIP_HINT, "Klik op het pictogram om te dempen, op de balk voor volume");

        put("pl",
            TITLE, "Czat głosowy - Ustawienia",
            ENABLE, "Włącz głos (przesyłaj mikrofon)",
            PTT_LABEL, "Klawisz mówienia (push-to-talk):",
            KEY_CURRENT, "Obecny: %s   (kliknij, aby zmienić)",
            KEY_PRESS, "Naciśnij klawisz...",
            MIC, "Mikrofon:",
            MIC_DEFAULT, "Domyślny systemowy",
            BOOST, "Wzmocnienie mikrofonu:",
            VOLUME, "Głośność innych:",
            RANGE, "Zasięg głosu w polach (ustawiany przez hosta):",
            CLOSE, "Zamknij",
            HUD, "Głos",
            CTRL_TALK, "Głos: Naciśnij, aby Mówić",
            CTRL_SETTINGS, "Głos: Otwórz Ustawienia",
            GLOBAL, "Głos globalny (host: bez odległości)",
            SHOW_ICON, "Pokaż ikonę mówienia",
            OPEN_MIC, "Otwarty mikrofon (bez push-to-talk)",
            THRESHOLD, "Próg otwartego mikrofonu (%):",
            LEVEL, "Poziom mikrofonu: %d%%",
            SHOW_LIST, "Pokaż, kto mówi (lista na HUD)",
            LIST_TITLE, "Mówi",
            TIP_MUTED, "Wyciszony",
            TIP_VOLUME, "Glosnosc: %d%%",
            TIP_HINT, "Kliknij ikone, aby wyciszyc, pasek, aby ustawic glosnosc");

        put("ru",
            TITLE, "Голосовой чат - Настройки",
            ENABLE, "Включить голос (передавать микрофон)",
            PTT_LABEL, "Клавиша разговора (push-to-talk):",
            KEY_CURRENT, "Текущая: %s   (нажмите, чтобы изменить)",
            KEY_PRESS, "Нажмите клавишу...",
            MIC, "Микрофон:",
            MIC_DEFAULT, "Системный по умолчанию",
            BOOST, "Усиление микрофона:",
            VOLUME, "Громкость других:",
            RANGE, "Дальность голоса в тайлах (задаёт хост):",
            CLOSE, "Закрыть",
            HUD, "Голос",
            CTRL_TALK, "Голосовой чат: Говорить (Push-to-Talk)",
            CTRL_SETTINGS, "Голосовой чат: Открыть настройки",
            GLOBAL, "Глобальный голос (хост: без дистанции)",
            SHOW_ICON, "Показывать значок речи",
            OPEN_MIC, "Открытый микрофон (без push-to-talk)",
            THRESHOLD, "Порог открытого микрофона (%):",
            LEVEL, "Уровень микрофона: %d%%",
            SHOW_LIST, "Показывать, кто говорит (список на HUD)",
            LIST_TITLE, "Говорят",
            TIP_MUTED, "Заглушен",
            TIP_VOLUME, "Громкость: %d%%",
            TIP_HINT, "Щелчок по значку - заглушить, по полосе - громкость");

        put("uk",
            TITLE, "Голосовий чат - Налаштування",
            ENABLE, "Увімкнути голос (передавати мікрофон)",
            PTT_LABEL, "Клавіша розмови (push-to-talk):",
            KEY_CURRENT, "Поточна: %s   (натисніть, щоб змінити)",
            KEY_PRESS, "Натисніть клавішу...",
            MIC, "Мікрофон:",
            MIC_DEFAULT, "Системний за умовчанням",
            BOOST, "Підсилення мікрофона:",
            VOLUME, "Гучність інших:",
            RANGE, "Дальність голосу в тайлах (визначає хост):",
            CLOSE, "Закрити",
            HUD, "Голос",
            CTRL_TALK, "Голосовий чат: Говорити (Push-to-Talk)",
            CTRL_SETTINGS, "Голосовий чат: Відкрити налаштування",
            GLOBAL, "Глобальний голос (хост: без дистанції)",
            SHOW_ICON, "Показувати значок мовлення",
            OPEN_MIC, "Відкритий мікрофон (без push-to-talk)",
            THRESHOLD, "Поріг відкритого мікрофона (%):",
            LEVEL, "Рівень мікрофона: %d%%",
            SHOW_LIST, "Показувати, хто говорить (список на HUD)",
            LIST_TITLE, "Говорять",
            TIP_MUTED, "Заглушено",
            TIP_VOLUME, "Гучність: %d%%",
            TIP_HINT, "Клік по значку - заглушити, по смузі - гучність");

        put("tr",
            TITLE, "Sesli Sohbet - Ayarlar",
            ENABLE, "Sesi etkinleştir (mikrofonu gönder)",
            PTT_LABEL, "Konuşma tuşu (bas-konuş):",
            KEY_CURRENT, "Geçerli: %s   (değiştirmek için tıkla)",
            KEY_PRESS, "Bir tuşa basın...",
            MIC, "Mikrofon:",
            MIC_DEFAULT, "Sistem varsayılanı",
            BOOST, "Mikrofon yükseltme:",
            VOLUME, "Diğerlerinin sesi:",
            RANGE, "Karo cinsinden konuşma menzili (host belirler):",
            CLOSE, "Kapat",
            HUD, "Ses",
            CTRL_TALK, "Sesli Sohbet: Bas-Konuş",
            CTRL_SETTINGS, "Sesli Sohbet: Ayarları Aç",
            GLOBAL, "Küresel ses (host: mesafesiz)",
            SHOW_ICON, "Konuşma simgesini göster",
            OPEN_MIC, "Açık mikrofon (bas-konuş olmadan)",
            THRESHOLD, "Açık mikrofon eşiği (%):",
            LEVEL, "Mikrofon seviyesi: %d%%",
            SHOW_LIST, "Kimin konuştuğunu göster (HUD listesi)",
            LIST_TITLE, "Konuşuyor",
            TIP_MUTED, "Susturuldu",
            TIP_VOLUME, "Ses: %d%%",
            TIP_HINT, "Susturmak icin simgeye, ses icin cubuga tikla");

        put("ja",
            TITLE, "ボイスチャット - 設定",
            ENABLE, "音声を有効化（マイクを送信）",
            PTT_LABEL, "発話キー（プッシュトゥトーク）:",
            KEY_CURRENT, "現在: %s （クリックで変更）",
            KEY_PRESS, "キーを押してください...",
            MIC, "マイク:",
            MIC_DEFAULT, "システム既定",
            BOOST, "マイクブースト:",
            VOLUME, "他の人の音量:",
            RANGE, "会話範囲（タイル、ホストが設定）:",
            CLOSE, "閉じる",
            HUD, "音声",
            CTRL_TALK, "ボイスチャット: 発話（プッシュトゥトーク）",
            CTRL_SETTINGS, "ボイスチャット: 設定を開く",
            GLOBAL, "グローバル音声（ホスト：距離無視）",
            SHOW_ICON, "発話アイコンを表示",
            OPEN_MIC, "オープンマイク（プッシュトゥトーク不要）",
            THRESHOLD, "オープンマイクのしきい値（%）:",
            LEVEL, "マイクレベル: %d%%",
            SHOW_LIST, "発話中の一覧を表示（HUD）",
            LIST_TITLE, "発話中",
            TIP_MUTED, "ミュート中",
            TIP_VOLUME, "音量: %d%%",
            TIP_HINT, "アイコンでミュート、バーで音量");

        put("kr",
            TITLE, "음성 채팅 - 설정",
            ENABLE, "음성 활성화 (마이크 전송)",
            PTT_LABEL, "말하기 키 (푸시투토크):",
            KEY_CURRENT, "현재: %s   (클릭하여 변경)",
            KEY_PRESS, "키를 누르세요...",
            MIC, "마이크:",
            MIC_DEFAULT, "시스템 기본값",
            BOOST, "마이크 부스트:",
            VOLUME, "다른 사람 음량:",
            RANGE, "말하기 범위(타일, 호스트가 설정):",
            CLOSE, "닫기",
            HUD, "음성",
            CTRL_TALK, "음성 채팅: 눌러서 말하기",
            CTRL_SETTINGS, "음성 채팅: 설정 열기",
            GLOBAL, "글로벌 음성 (호스트: 거리 무시)",
            SHOW_ICON, "말하기 아이콘 표시",
            OPEN_MIC, "오픈 마이크 (푸시투토크 없이)",
            THRESHOLD, "오픈 마이크 임계값 (%):",
            LEVEL, "마이크 레벨: %d%%",
            SHOW_LIST, "말하는 사람 목록 표시 (HUD)",
            LIST_TITLE, "말하는 중",
            TIP_MUTED, "음소거됨",
            TIP_VOLUME, "음량: %d%%",
            TIP_HINT, "아이콘 클릭으로 음소거, 바 클릭으로 음량");

        put("zh-CN",
            TITLE, "语音聊天 - 设置",
            ENABLE, "启用语音（传输麦克风）",
            PTT_LABEL, "说话按键（按键说话）：",
            KEY_CURRENT, "当前：%s   （点击更改）",
            KEY_PRESS, "请按一个键...",
            MIC, "麦克风：",
            MIC_DEFAULT, "系统默认",
            BOOST, "麦克风增益：",
            VOLUME, "他人音量：",
            RANGE, "语音范围（格，由房主设置）：",
            CLOSE, "关闭",
            HUD, "语音",
            CTRL_TALK, "语音聊天：按键说话",
            CTRL_SETTINGS, "语音聊天：打开设置",
            GLOBAL, "全局语音（房主：无距离）",
            SHOW_ICON, "显示说话图标",
            OPEN_MIC, "开放麦克风（无需按键说话）",
            THRESHOLD, "开放麦克风阈值（%）：",
            LEVEL, "麦克风电平：%d%%",
            SHOW_LIST, "显示正在说话的人（HUD 列表）",
            LIST_TITLE, "正在说话",
            TIP_MUTED, "已静音",
            TIP_VOLUME, "音量：%d%%",
            TIP_HINT, "点击图标静音，点击进度条调音量");

        put("zh-TW",
            TITLE, "語音聊天 - 設定",
            ENABLE, "啟用語音（傳輸麥克風）",
            PTT_LABEL, "說話按鍵（按鍵說話）：",
            KEY_CURRENT, "目前：%s   （點擊變更）",
            KEY_PRESS, "請按一個鍵...",
            MIC, "麥克風：",
            MIC_DEFAULT, "系統預設",
            BOOST, "麥克風增益：",
            VOLUME, "他人音量：",
            RANGE, "語音範圍（格，由房主設定）：",
            CLOSE, "關閉",
            HUD, "語音",
            CTRL_TALK, "語音聊天：按鍵說話",
            CTRL_SETTINGS, "語音聊天：開啟設定",
            GLOBAL, "全域語音（房主：無距離）",
            SHOW_ICON, "顯示說話圖示",
            OPEN_MIC, "開放麥克風（無需按鍵說話）",
            THRESHOLD, "開放麥克風閾值（%）：",
            LEVEL, "麥克風電平：%d%%",
            SHOW_LIST, "顯示正在說話的人（HUD 清單）",
            LIST_TITLE, "正在說話",
            TIP_MUTED, "已靜音",
            TIP_VOLUME, "音量：%d%%",
            TIP_HINT, "點擊圖示靜音，點擊進度條調音量");
    }
}
