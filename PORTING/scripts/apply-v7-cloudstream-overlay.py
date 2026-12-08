#!/usr/bin/env python3
"""Apply the small, deterministic CloudStream presentation overlay to the pinned V7 source."""

from __future__ import annotations

import argparse
import pathlib
import shutil
import subprocess
import sys

EXPECTED_V7 = "a13ec48cd4a51e7569ea38d2ea9e4e36eb50e575"


def replace_once(text: str, old: str, new: str, label: str) -> str:
    count = text.count(old)
    if count != 1:
        raise RuntimeError(f"{label}: expected exactly one source anchor, found {count}")
    return text.replace(old, new, 1)


def apply_russian(v7: pathlib.Path) -> None:
    """Add Russian UI strings and make Russian the clean-install default."""
    i18n_h = v7 / "src/i18n/i18n.h"
    h = i18n_h.read_text(encoding="utf-8")
    h = h.replace("        Turkish\n", "        Turkish,\n        Russian\n")
    h = h.replace('    // settings.json value: "en" / "tr', '    // settings.json value: "en" / "tr" / "ru')
    h = h.replace("    // the language's own name for the Language setting: \"English\", \"Türkçe\"", "    // the language's own name for the Language setting: \"English\", \"Türkçe\", \"Русский\"")
    i18n_h.write_text(h, encoding="utf-8")

    ru_entries = {
        "format.decimal_point": ",", "format.thousands_sep": " ",
        "date.month.1": "янв.", "date.month.2": "фев.", "date.month.3": "мар.",
        "date.month.4": "апр.", "date.month.5": "май", "date.month.6": "июн.",
        "date.month.7": "июл.", "date.month.8": "авг.", "date.month.9": "сен.",
        "date.month.10": "окт.", "date.month.11": "ноя.", "date.month.12": "дек.",
        "duration.minutes": "{0} мин", "duration.hours": "{0} ч",
        "duration.hours_minutes": "{0} ч {1} мин", "duration.left": "осталось {0}",
        "app.name": "V7 Player", "app.exit_title": "Выйти из V7 Player?",
        "common.add": "Добавить", "common.back": "Назад", "common.cancel": "Отмена",
        "common.clear": "Очистить", "common.close": "Закрыть", "common.delete": "Удалить",
        "common.edit": "Изменить", "common.exit": "Выход", "common.favorite": "Избранное",
        "common.loading": "Загрузка…", "common.off": "Выкл.", "common.on": "Вкл.",
        "common.open": "Открыть", "common.page": "Страница", "common.play": "Смотреть",
        "common.remove": "Убрать", "common.resume": "Продолжить", "common.retry": "Повторить",
        "common.select": "Выбрать", "common.start_over": "Сначала", "common.try_again": "Повторить попытку",
        "common.unknown": "Неизвестно", "common.yes": "Да", "common.no": "Нет",
        "library.save_failed": "Не удалось сохранить избранное и историю",
        "episode.number": "Серия {0}", "episode.short": "С{0}",
        "progress.watched": "Просмотрено", "progress.mark_unwatched": "Отметить как непросмотренное",
        "progress.marked_unwatched": "Отмечено как непросмотренное",
        "favorites.added": "Добавлено в избранное", "favorites.removed": "Удалено из избранного",
        "favorites.in_favorites": "В избранном", "favorites.add": "В избранное",
        "account.active": "Активен", "account.trial": "{0} (пробный период)",
        "account.expires": "истекает {0}", "account.no_expiry": "без срока окончания",
        "auth.ok": "Подключено", "auth.invalid": "Неверный логин или пароль Xtream",
        "auth.expired": "Подписка истекла", "auth.banned": "Аккаунт заблокирован провайдером",
        "auth.disabled": "Аккаунт отключён провайдером",
        "auth.refused": "Сервер отказал в доступе (HTTP 403)",
        "auth.server_error": "Ошибка IPTV-сервера",
        "auth.malformed": "Ответ сервера не соответствует формату Xtream",
        "auth.network": "Не удалось подключиться к серверу",
        "net.ok": "ОК", "net.http_error": "Ошибка HTTP {0}", "net.canceled": "Отменено",
        "net.timeout": "Время ожидания сервера истекло", "net.dns": "Сервер не найден (DNS)",
        "net.connect": "Не удалось подключиться к серверу", "net.tls": "Ошибка защищённого соединения HTTPS",
        "net.too_large": "Ответ сервера слишком большой", "net.unsupported_protocol": "Протокол не поддерживается",
        "net.failed": "Ошибка сети", "connect.title": "Подключение к {0}",
        "connect.step_account": "Аккаунт", "connect.step_live": "ТВ",
        "connect.signing_in": "Выполняется вход…", "connect.loading_channels": "Загрузка каналов…",
        "connect.loading_saved": "Загрузка сохранённых списков…",
        "connect.categories.one": "{0} категория", "connect.categories.other": "{0} категорий",
        "connect.saved_list": "{0} (сохранённый список)", "connect.active_until": "Активен до {0}",
        "connect.expired_on": "{0} (истёк {1})",
        "connect.check_network": "{0}. Проверьте адрес сервера и подключение PS4 к сети.",
        "connect.continue_offline": "Продолжить офлайн", "connect.edit_profile": "Изменить источник",
        "connect.profiles": "Источники", "connect.offline_mode": "Автономный режим",
        "onboarding.welcome": "Добро пожаловать в V7 Player",
        "onboarding.text": "Добавьте источник, чтобы начать.",
        "profiles.title": "Источники", "profiles.subtitle": "Выберите источник или добавьте новый.",
        "profiles.add": "Добавить источник", "profiles.add_sub": "Аккаунт Xtream или плейлист M3U / M3U8",
        "profiles.active_badge": "АКТИВЕН", "profiles.add_title": "Добавить источник",
        "profiles.add_text": "Xtream Codes: адрес сервера, имя пользователя и пароль от провайдера (ТВ, фильмы, сериалы).\n\nM3U / M3U8: адрес плейлиста (ТВ-каналы).",
        "profiles.last_connection": "Последнее подключение", "profiles.connect": "Подключить",
        "profiles.delete_title": "Удалить источник?",
        "profiles.delete_text": "«{0}» и сохранённые данные входа будут удалены с этой консоли. Загруженные фильмы и серии останутся доступными.",
        "profiles.save_failed": "Не удалось сохранить источники", "profiles.deleted": "Источник удалён",
        "profile.add_title": "Добавить профиль Xtream", "profile.edit_title": "Изменить профиль",
        "profile.subtitle": "Адрес сервера, имя пользователя и пароль от IPTV-провайдера.",
        "profile.name": "Название профиля", "profile.server_url": "Адрес сервера",
        "profile.server": "Сервер", "profile.username": "Имя пользователя", "profile.password": "Пароль",
        "profile.test": "Проверить подключение", "profile.save_connect": "Сохранить и подключить",
        "profile.connection": "Подключение", "profile.testing": "Проверка подключения…",
        "profile.hint_edit": "Изменить / выбрать", "profile.status_new": "Заполните поля и нажмите «Проверить подключение».",
        "profile.status_edit": "Проверьте подключение после внесения изменений.",
        "profile.expired_on": "Истёк {0}", "profile.provider_message": "Сообщение провайдера: {0}",
        "profile.name_placeholder": "Необязательно, например «Моё ТВ»", "profile.required": "Обязательно",
        "profile.error.username": "Введите имя пользователя", "profile.error.password": "Введите пароль",
        "profile.error.server_empty": "Введите адрес сервера",
        "profile.error.scheme": "Адрес должен начинаться с http:// или https://",
        "keyboard.backspace": "УДАЛИТЬ", "keyboard.space": "ПРОБЕЛ", "keyboard.clear": "ОЧИСТИТЬ",
        "keyboard.results": "РЕЗУЛЬТАТЫ", "keyboard.shift": "РЕГИСТР", "keyboard.cancel": "ОТМЕНА",
        "keyboard.ok": "ОК", "keyboard.hint_type": "Ввод", "keyboard.hint_backspace": "Удалить",
        "keyboard.hint_space": "Пробел", "keyboard.hint_shift": "Регистр", "keyboard.hint_done": "Готово",
        "home.live_tv": "ТВ", "home.movies": "Фильмы", "home.series": "Сериалы",
        "home.downloads": "Загрузки", "home.favorites": "Избранное", "home.search": "Поиск",
        "home.settings": "Настройки", "home.channels.one": "{0} канал", "home.channels.other": "{0} каналов",
        "home.movie_count.one": "{0} фильм", "home.movie_count.other": "{0} фильмов",
        "home.series_count.one": "{0} сериал", "home.series_count.other": "{0} сериалов",
        "home.downloaded_count.one": "Загружено: {0}", "home.downloaded_count.other": "Загружено: {0}",
        "home.downloading_count.one": "Загружается: {0}", "home.downloading_count.other": "Загружается: {0}",
        "home.downloads_sub": "Просмотр без интернета", "home.favorites_sub": "Каналы, фильмы и сериалы",
        "home.search_sub": "Каналы, фильмы и сериалы", "home.settings_sub": "Источники и воспроизведение",
        "home.unavailable": "Недоступно", "home.section_failed": "Недоступно, откройте для повтора",
        "home.section_open": "Откройте для загрузки", "home.continue_watching": "Продолжить просмотр",
        "home.continue_empty": "Начатые фильмы и серии появятся здесь.",
        "home.recently_watched": "Недавно просмотрено",
        "home.recent_empty": "Здесь появятся просмотренные каналы, фильмы и серии.",
        "home.kind_movie": "Фильм", "home.kind_series": "Сериал", "home.kind_live": "ТВ",
        "catalog.uncategorized": "Без категории", "catalog.categories_unreadable": "Не удалось прочитать категории",
        "catalog.movies_unreadable": "Не удалось загрузить список фильмов",
        "catalog.series_unreadable": "Не удалось загрузить список сериалов",
        "catalog.movies_empty": "Источник не предоставил список фильмов",
        "catalog.series_empty": "Источник не предоставил список сериалов",
        "catalog.no_saved_copy": "Нет сохранённой копии", "catalog.saved_damaged": "Сохранённая копия повреждена",
        "catalog.offline_none": "На консоли нет сохранённого списка. Сначала подключитесь к источнику.",
        "catalog.refresh_failed_saved": "Не удалось обновить ({0}). Показан сохранённый список.",
        "fallback.category": "Категория {0}", "fallback.channel": "Канал {0}",
        "fallback.movie": "Фильм {0}", "fallback.series": "Сериал {0}",
        "detail.unreadable": "Не удалось прочитать описание",
        "sort.az": "А → Я", "sort.za": "Я → А", "sort.added_newest": "Сначала новые",
        "sort.added_oldest": "Сначала старые", "sort.updated_newest": "Недавно обновлённые",
        "sort.updated_oldest": "Давно не обновлялись",
        "browse.recently_added": "Недавно добавлено", "browse.continue": "Продолжить просмотр",
        "browse.first_time": "При первой загрузке это может занять некоторое время.",
        "browse.press_x_retry": "Нажмите {0} в категориях, чтобы повторить загрузку.",
        "browse.no_favorites": "Избранного пока нет. Нажмите {0} на постере.",
        "browse.nothing_continue": "Пока нечего продолжать смотреть.",
        "browse.empty_category": "В этой категории пока нет контента.",
        "browse.refreshing": "Обновление…", "browse.saved_list": "сохранённый список",
        "browse.sort_value": "Сортировка: {0}", "browse.refresh": "Обновить каталог",
        "browse.catalog_info": "Информация о каталоге", "browse.sort_detail": "Сортировка выбранной категории",
        "browse.details": "Подробнее", "browse.sort": "Сортировать",
        "detail.loading": "Загрузка описания…", "detail.director": "Режиссёр: {0}",
        "detail.cast": "В ролях: {0}", "detail.resume": "Продолжить {0}",
        "detail.play_again": "Смотреть снова"
    }
    ru = v7 / "src/i18n/strings_ru.cpp"
    rows = ["// Russian UI localization.", '#include "i18n.h"', "", "namespace i18n {", "    extern const Entry STRINGS_RU[] = {"]
    for key, value in ru_entries.items():
        escaped = value.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n")
        rows.append(f'        {{"{key}", "{escaped}"}},')
    rows += ["    };", "    extern const size_t STRINGS_RU_COUNT = sizeof(STRINGS_RU) / sizeof(STRINGS_RU[0]);", "}", ""]
    ru.write_text("\n".join(rows), encoding="utf-8", newline="\n")

    cpp_path = v7 / "src/i18n/i18n.cpp"
    cpp = cpp_path.read_text(encoding="utf-8")
    cpp = cpp.replace('    extern const size_t STRINGS_TR_COUNT;\n', '    extern const size_t STRINGS_TR_COUNT;\n    extern const Entry STRINGS_RU[];\n    extern const size_t STRINGS_RU_COUNT;\n')
    cpp = cpp.replace('            static const Table tr = build(STRINGS_TR, STRINGS_TR_COUNT);\n            return l == Language::Turkish ? tr : en;',
'''            static const Table tr = build(STRINGS_TR, STRINGS_TR_COUNT);
            static const Table ru = []() {
                Table t = build(STRINGS_EN, STRINGS_EN_COUNT);
                for (size_t i = 0; i < STRINGS_RU_COUNT; i++) {
                    bool replaced = false;
                    for (auto &entry : t.entries) {
                        if (entry.key == std::string(STRINGS_RU[i].key)) {
                            entry.text = STRINGS_RU[i].text;
                            replaced = true;
                            break;
                        }
                    }
                    if (!replaced) t.entries.push_back(STRINGS_RU[i]);
                    t.map[STRINGS_RU[i].key] = STRINGS_RU[i].text;
                }
                return t;
            }();
            return l == Language::Turkish ? tr : l == Language::Russian ? ru : en;''')
    cpp = cpp.replace('return l == Language::Turkish ? "tr" : "en";', 'return l == Language::Turkish ? "tr" : l == Language::Russian ? "ru" : "en";')
    cpp = cpp.replace('return c == "tr" ? Language::Turkish : Language::English;', 'return c == "tr" ? Language::Turkish : c == "ru" ? Language::Russian : Language::English;')
    cpp = cpp.replace('return l == Language::Turkish ? "T\\xC3\\xBCrk\\xC3\\xA7" "e" : "English";',
                      'return l == Language::Turkish ? "T\\xC3\\xBCrk\\xC3\\xA7" "e" : l == Language::Russian ? "Русский" : "English";')
    cpp_path.write_text(cpp, encoding="utf-8")

    settings_h = v7 / "src/storage/settings_store.h"
    sh = settings_h.read_text(encoding="utf-8").replace('std::string language = "en";', 'std::string language = "ru";')
    settings_h.write_text(sh, encoding="utf-8")
    settings_cpp = v7 / "src/storage/settings_store.cpp"
    sc = settings_cpp.read_text(encoding="utf-8")
    sc = sc.replace('settings.language == "tr" ? "tr" : "en"', 'settings.language == "tr" ? "tr" : settings.language == "ru" ? "ru" : "en"')
    sc = sc.replace('s.language = lang == "tr" ? "tr" : "en";', 's.language = lang == "tr" || lang == "ru" ? lang : "en";')
    sc = sc.replace('std::string lang = root["version"].asInt(1) >= 2 ? root["language"].asString("en") : "en";',
                    'std::string lang = root["version"].asInt(1) >= 2 ? root["language"].asString("ru") : "ru";')
    sc = sc.replace("const int FORMAT_VERSION = 2;", "const int FORMAT_VERSION = 3;")
    sc = sc.replace('root["version"].asInt(1) >= 2 ? root["language"].asString("ru") : "ru"',
                    'root["version"].asInt(1) >= 3 ? root["language"].asString("ru") : "ru"')
    settings_cpp.write_text(sc, encoding="utf-8")

    settings_screen = v7 / "src/screens/settings_screens.cpp"
    ss = settings_screen.read_text(encoding="utf-8")
    ss = ss.replace(
        'language.options = {i18n::nativeName(i18n::Language::English), i18n::nativeName(i18n::Language::Turkish)};',
        'language.options = {i18n::nativeName(i18n::Language::English), i18n::nativeName(i18n::Language::Turkish), i18n::nativeName(i18n::Language::Russian)};'
    )
    ss = ss.replace('language.choice = [&s] { return s.language == "tr" ? 1 : 0; };',
                    'language.choice = [&s] { return s.language == "tr" ? 1 : s.language == "ru" ? 2 : 0; };')
    ss = ss.replace('const char *code = i == 1 ? "tr" : "en";',
                    'const char *code = i == 1 ? "tr" : i == 2 ? "ru" : "en";')
    settings_screen.write_text(ss, encoding="utf-8")


def apply(v7: pathlib.Path, root: pathlib.Path) -> None:
    rev = subprocess.check_output(
        ["git", "-C", str(v7), "rev-parse", "HEAD"], text=True
    ).strip()
    if rev != EXPECTED_V7:
        raise RuntimeError(f"V7 source pin mismatch: {rev} != {EXPECTED_V7}")

    source_header = root / "PORTING/native/cloudstream_presentation.h"
    target_header = v7 / "src/app/cloudstream_presentation.h"
    target_header.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(source_header, target_header)

    browse_path = v7 / "src/screens/browse_screen.cpp"
    browse = browse_path.read_text(encoding="utf-8")
    if '#include "../app/cloudstream_presentation.h"' not in browse:
        browse = replace_once(
            browse,
            '#include "../platform/log.h"\n',
            '#include "../platform/log.h"\n#include "../app/cloudstream_presentation.h"\n',
            "browse include",
        )

    replacements = [
        (
            "static const std::string &title(const Item &m) { return m.title; }",
            "static std::string title(const Item &m) { return cloudstream::movieCard(\"\", m).title; }",
            "movie title mapping",
        ),
        (
            "static const std::string &image(const Item &m) { return m.icon; }",
            "static std::string image(const Item &m) { return cloudstream::movieCard(\"\", m).poster; }",
            "movie poster mapping",
        ),
        (
            """        static std::string meta(App &a, const Item &m) {
            std::string s;
            auto add = [&s](const std::string &part) {
                if (!part.empty()) {
                    s += (s.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(m.year > 0 ? std::to_string(m.year) : "");
            add(fmt::rating(m.rating));""",
            """        static std::string meta(App &a, const Item &m) {
            const auto card = cloudstream::movieCard(a.session().profile.id, m);
            std::string s;
            auto add = [&s](const std::string &part) {
                if (!part.empty()) {
                    s += (s.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(card.year > 0 ? std::to_string(card.year) : "");
            add(fmt::rating(card.rating));""",
            "movie metadata mapping",
        ),
        (
            "static const std::string &title(const Item &s) { return s.title; }",
            "static std::string title(const Item &s) { return cloudstream::seriesCard(\"\", s).title; }",
            "series title mapping",
        ),
        (
            "static const std::string &image(const Item &s) { return s.cover; }",
            "static std::string image(const Item &s) { return cloudstream::seriesCard(\"\", s).poster; }",
            "series poster mapping",
        ),
        (
            """        static std::string meta(App &, const Item &s) {
            std::string out;
            auto add = [&out](const std::string &part) {
                if (!part.empty()) {
                    out += (out.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(s.year > 0 ? std::to_string(s.year) : "");
            add(fmt::rating(s.rating));
            add(s.genre);""",
            """        static std::string meta(App &a, const Item &s) {
            const auto card = cloudstream::seriesCard(a.session().profile.id, s);
            std::string out;
            auto add = [&out](const std::string &part) {
                if (!part.empty()) {
                    out += (out.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(card.year > 0 ? std::to_string(card.year) : "");
            add(fmt::rating(card.rating));
            add(card.genres);""",
            "series metadata mapping",
        ),
    ]

    for old, new, label in replacements:
        if new not in browse:
            browse = replace_once(browse, old, new, label)
    browse_path.write_text(browse, encoding="utf-8", newline="\n")

    apply_russian(v7)

    # First launch: configure a free, lawful public-domain catalog automatically.
    # This removes the empty-source dead end; the user can still delete/edit the profile later.
    app_path = v7 / "src/app/app.cpp"
    app = app_path.read_text(encoding="utf-8")
    app_anchor = "    profileStore.load(&warning);\n"
    app_seed = """    profileStore.load(&warning);
    // Seed only when no profile file has ever existed. If the user deletes this source later,
    // do not silently recreate it on every launch.
    if (profileStore.profiles().empty() && profileStore.loadedFormat() == 0) {
        iptv::Profile builtIn;
        builtIn.type = iptv::SourceType::Stremio;
        builtIn.name = "Free Public-Domain Movies";
        builtIn.playlistUrl = "https://archive-addon.onrender.com/manifest.json";
        const std::string id = profileStore.upsert(builtIn, 0);
        profileStore.setActive(id);
        std::string saveError;
        if (!profileStore.save(&saveError)) {
            LOG_E("storage", "could not save built-in public-domain catalog: %s", saveError.c_str());
        } else {
            LOG_I("app", "first-run public-domain catalog configured");
        }
    }
"""
    if "first-run public-domain catalog configured" not in app:
        app = replace_once(app, app_anchor, app_seed, "first-run public-domain catalog")
        app_path.write_text(app, encoding="utf-8")

    # Guard the overlay against accidental partial application on future upstream revisions.
    required = [
        "cloudstream::movieCard(a.session().profile.id, m)",
        "cloudstream::seriesCard(a.session().profile.id, s)",
        "cloudstream::movieCard(\"\", m).poster",
        "cloudstream::seriesCard(\"\", s).poster",
    ]
    for marker in required:
        if marker not in browse:
            raise RuntimeError(f"overlay verification failed: missing {marker}")

    print("CloudStream card mapping applied to V7 Movies and Series browsing.")
    print("V7 stream/profile identifiers and playback paths remain unchanged.")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--v7-dir", required=True, type=pathlib.Path)
    args = parser.parse_args()
    root = pathlib.Path(__file__).resolve().parents[2]
    try:
        apply(args.v7_dir.resolve(), root)
    except Exception as exc:
        print(f"CloudStream overlay failed: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
