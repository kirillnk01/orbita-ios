package ru.orbita.shared.core

object DemoConfig {
    const val GUID = "demo-student-001"
    const val APIKEY = "demo-apikey"
    const val SID = "demo-sid"
    const val SESSION_ID = "demo-session"
    const val NAME = "Демин Алексей Сергеевич"
    const val GRADE = "8 А"
    const val SCHOOL = "Демо-школа"
    const val SCHOOL_GUID = "demo-school"
    const val PREFIX = "demo-"
    const val ASSET = "demo/seed.json"
}

object AppConfig {
    const val BASE_URL = "https://mp.edu.orb.ru/api/v2/"
    const val NEWS_BASE_URL = "https://edu.orb.ru/api/"
    const val ESIA_START_URL = "https://edu.orb.ru/auth/rsaag/redirect/?returnTo=https://edu.orb.ru"
    const val ESIA_FALLBACK_URL = "https://edu.orb.ru/auth/rsaag/redirect-mobile"
    const val ESIA_HOST = "edu.orb.ru"
    const val DASHBOARD_HOST = "mp.edu.orb.ru"
    const val PUBLIC_API_KEY = "f1xp2e0i9qb4p0dfx1p2z8tvaonc"
    const val ALT_API_KEY = "gqhy671nmn3478fhsdjf4f09f45sf4fg4lf842d1"
    const val APP_LABEL = "Орбита"
    const val APP_FULL_NAME = "Электронный дневник"
    const val PRIVACY_URL = "https://chso.kirillnk.cc.cd/privacy.html"
    const val SUPPORT_URL = "https://github.com/kirillnk01/csho/issues"
    const val USER_AGENT = "Orbita/36.15.02 (iOS; offline-first)"
    const val ANNOUNCEMENT_DOC_URL =
        "https://docs.google.com/document/d/1bZDNh_XFElbTR2KX4RGNJ1czhL1E2E-N8hveiXENXa0/edit?tab=t.0"
    const val CONNECT_TIMEOUT_MS = 8000L
    const val READ_TIMEOUT_MS = 10000L
    const val MAX_RETRIES = 2
    const val DB_NAME = "orbita.db"
    const val SETTINGS_NAME = "orbita_settings"
    const val BACKUP_FOLDER = "backups"
    const val NOTIFICATION_CHANNEL_GRADES = "grades"
    const val NOTIFICATION_CHANNEL_GRADES_V2 = "grades_v2"
    const val NOTIFICATION_GROUP_GRADES = "csho.grades"
    const val NOTIFICATION_CHANNEL_HOMEWORK = "homework"
    const val NOTIFICATION_CHANNEL_SCHEDULE = "schedule"
    const val NOTIFICATION_CHANNEL_REMINDERS = "reminders"
    const val GRADE_NOTIFY_WINDOW_DAYS = 7L
    const val ALLOWED_ESIA_DOMAINS = "orb.ru,gosuslugi.ru,gu-st.ru"
}
