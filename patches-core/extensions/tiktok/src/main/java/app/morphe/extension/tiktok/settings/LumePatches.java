package app.morphe.extension.tiktok.settings;

import android.app.Activity;
import android.content.Context;
import android.preference.EditTextPreference;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceGroup;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import app.morphe.extension.shared.settings.Setting;
import app.morphe.extension.tiktok.settings.preference.ChoicePreference;
import app.morphe.extension.tiktok.settings.preference.NumberInputPreference;
import app.morphe.extension.tiktok.settings.preference.SectionHeadingPreference;
import app.morphe.extension.tiktok.settings.preference.SwitchListPreference;
import app.morphe.extension.tiktok.settings.preference.categories.CommentsPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.DebugPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.DownloadsPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.ExtensionPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.FeedFilterPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.FeedNavigationPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.InboxPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.InterfacePreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.PlaybackPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.PrivacyPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.ScreenTimePreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.SharePreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.SimSpoofPreferenceCategory;

/**
 * Direct compile-time facade exposed to Lume's Material You Compose settings UI.
 * Never opens the legacy settings Activity.
 */
@SuppressWarnings({"deprecation", "unused"})
public final class LumePatches {
    private static final Pattern BRAND_PATTERN = Pattern.compile("\\bHushfeed\\b", Pattern.CASE_INSENSITIVE);
    private static volatile boolean loaded = false;

    private LumePatches() {}

    public static void ensureLoaded() {
        if (loaded) return;
        synchronized (LumePatches.class) {
            if (loaded) return;
            SettingsStatus.load();
            loaded = true;
        }
    }

    private static String brand(String text) {
        if (text == null || text.isEmpty()) return "";
        return BRAND_PATTERN.matcher(text).replaceAll("Lume");
    }

    private static Map<String, Object> subMap(String id, String title) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("title", title);
        return m;
    }

    private static Map<String, Object> catMap(String id, String title, String icon, List<Map<String, Object>> subs) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("title", title);
        m.put("icon", icon);
        m.put("subSections", subs);
        return m;
    }

    private static boolean isSubAvailable(String subId) {
        switch (subId) {
            case "feed_filter": return FeedFilterPreferenceCategory.isAvailable();
            case "feed_nav": return FeedNavigationPreferenceCategory.isAvailable();
            case "comments": return CommentsPreferenceCategory.isAvailable();
            case "inbox": return InboxPreferenceCategory.isAvailable();
            case "share": return SharePreferenceCategory.isAvailable();
            case "playback": return PlaybackPreferenceCategory.isAvailable();
            case "downloads": return DownloadsPreferenceCategory.isAvailable();
            case "privacy": return PrivacyPreferenceCategory.isAvailable();
            case "region": return SimSpoofPreferenceCategory.isAvailable();
            case "interface": return InterfacePreferenceCategory.isAvailable();
            case "behavior": return ExtensionPreferenceCategory.isAvailable();
            case "screen_time": return ScreenTimePreferenceCategory.isAvailable();
            case "diagnostics":
            case "backup":
                return true;
            default:
                return false;
        }
    }

    private static PreferenceCategory createSubCategory(Context context, PreferenceScreen screen, String subId) {
        switch (subId) {
            case "feed_filter": return new FeedFilterPreferenceCategory(context, screen);
            case "feed_nav": return new FeedNavigationPreferenceCategory(context, screen);
            case "comments": return new CommentsPreferenceCategory(context, screen);
            case "inbox": return new InboxPreferenceCategory(context, screen);
            case "share": return new SharePreferenceCategory(context, screen);
            case "playback": return new PlaybackPreferenceCategory(context, screen);
            case "downloads": return new DownloadsPreferenceCategory(context, screen);
            case "privacy": return new PrivacyPreferenceCategory(context, screen);
            case "region": return new SimSpoofPreferenceCategory(context, screen);
            case "interface": return new InterfacePreferenceCategory(context, screen);
            case "behavior": return new ExtensionPreferenceCategory(context, screen);
            case "screen_time": return new ScreenTimePreferenceCategory(context, screen);
            case "diagnostics": return new DebugPreferenceCategory(context, screen);
            default: return null;
        }
    }

    public static List<Map<String, Object>> getAvailableCategories() {
        ensureLoaded();
        List<Map<String, Object>> out = new ArrayList<>();

        addCategoryIfAvailable(out, "feed_content", "Feed & Content", "FEED",
                new String[]{"feed_filter", "feed_nav", "comments", "inbox", "share"},
                new String[]{"Feed Filter", "Navigation", "Comments", "Inbox", "Share"});
        addCategoryIfAvailable(out, "playback_media", "Playback & Media", "PLAYBACK",
                new String[]{"playback", "downloads"},
                new String[]{"Playback", "Downloads"});
        addCategoryIfAvailable(out, "privacy_region", "Privacy & Region", "PRIVACY",
                new String[]{"privacy", "region"},
                new String[]{"Privacy", "Region & SIM"});
        addCategoryIfAvailable(out, "appearance_theme", "Interface & Theme", "APPEARANCE",
                new String[]{"interface"},
                new String[]{"Interface"});
        addCategoryIfAvailable(out, "behavior_limits", "Behavior & Limits", "BEHAVIOR",
                new String[]{"behavior", "screen_time"},
                new String[]{"Behavior", "Screen Time"});
        addCategoryIfAvailable(out, "data_diagnostics", "Data & Diagnostics", "DIAGNOSTICS",
                new String[]{"diagnostics", "backup"},
                new String[]{"Diagnostics", "Backup & Restore"});

        return out;
    }

    private static void addCategoryIfAvailable(
            List<Map<String, Object>> out,
            String id,
            String title,
            String icon,
            String[] subIds,
            String[] subTitles
    ) {
        List<Map<String, Object>> subs = new ArrayList<>();
        for (int i = 0; i < subIds.length; i++) {
            if (isSubAvailable(subIds[i])) {
                subs.add(subMap(subIds[i], subTitles[i]));
            }
        }
        if (!subs.isEmpty()) {
            out.add(catMap(id, title, icon, subs));
        }
    }

    private static PreferenceScreen createScratchScreen(Activity activity) {
        try {
            Constructor<PreferenceManager> ctor = PreferenceManager.class.getDeclaredConstructor(Activity.class, int.class);
            ctor.setAccessible(true);
            PreferenceManager pm = ctor.newInstance(activity, 100);
            Method create = PreferenceManager.class.getDeclaredMethod("createPreferenceScreen", Context.class);
            create.setAccessible(true);
            return (PreferenceScreen) create.invoke(pm, activity);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String resolveSummary(Preference pref) {
        CharSequence rawCs = pref.getSummary();
        String raw = rawCs == null ? "" : rawCs.toString().trim();
        if (pref instanceof ListPreference && raw.contains("%s")) {
            CharSequence entryCs = ((ListPreference) pref).getEntry();
            String entry = entryCs == null ? "" : entryCs.toString().trim();
            return brand(raw.replace("%s", entry).trim());
        }
        return brand(raw);
    }

    private static Map<String, Object> toItemMap(Preference pref, PreferenceScreen screen) {
        String key = pref.getKey();
        if (key == null || key.isEmpty()) {
            CharSequence t = pref.getTitle();
            key = pref.getClass().getSimpleName() + ":" + (t == null ? "" : t.toString());
        }
        String title = brand(pref.getTitle() == null ? "" : pref.getTitle().toString().trim());
        String summary = resolveSummary(pref);

        Map<String, Object> m = new HashMap<>();
        m.put("key", key);
        m.put("title", title);
        m.put("summary", summary);
        m.put("enabled", pref.isEnabled());
        m.put("pref", pref);
        m.put("screen", screen);

        if (pref instanceof SwitchPreference) {
            m.put("type", "toggle");
            m.put("checked", ((SwitchPreference) pref).isChecked());
        } else if (pref instanceof ListPreference) {
            ListPreference lp = (ListPreference) pref;
            CharSequence[] rawEntries = lp.getEntries();
            CharSequence[] rawValues = lp.getEntryValues();
            List<String> entries = new ArrayList<>();
            List<String> values = new ArrayList<>();
            if (rawEntries != null) {
                for (CharSequence cs : rawEntries) entries.add(brand(cs == null ? "" : cs.toString()));
            }
            if (rawValues != null) {
                for (CharSequence cs : rawValues) values.add(cs == null ? "" : cs.toString());
            }
            String curVal = lp.getValue();
            if (curVal == null && !values.isEmpty()) curVal = values.get(0);
            if (curVal == null) curVal = "";
            boolean isSlider = pref instanceof ChoicePreference && ((ChoicePreference) pref).isSlider();
            m.put("type", "choice");
            m.put("entries", entries);
            m.put("entryValues", values);
            m.put("value", curVal);
            m.put("isSlider", isSlider);
        } else if (pref instanceof SwitchListPreference) {
            SwitchListPreference slp = (SwitchListPreference) pref;
            List<Map<String, Object>> checkItems = new ArrayList<>();
            for (SwitchListPreference.Item item : slp.items()) {
                Map<String, Object> ci = new HashMap<>();
                ci.put("key", item.setting.key);
                ci.put("label", brand(item.label));
                ci.put("checked", Boolean.TRUE.equals(item.setting.savedValue()));
                checkItems.add(ci);
            }
            m.put("type", "checklist");
            m.put("items", checkItems);
        } else if (pref instanceof EditTextPreference) {
            EditTextPreference etp = (EditTextPreference) pref;
            boolean isNumber = pref instanceof NumberInputPreference;
            String curVal = isNumber
                    ? ((NumberInputPreference) pref).getValue()
                    : (etp.getText() == null ? "" : etp.getText());
            m.put("type", "text_input");
            m.put("value", curVal == null ? "" : curVal);
            m.put("isNumber", isNumber);
            if (isNumber) {
                NumberInputPreference np = (NumberInputPreference) pref;
                m.put("minValue", np.getMinValue());
                m.put("maxValue", np.getMaxValue());
            }
        } else {
            m.put("type", "action");
        }
        return m;
    }

    private static Map<String, Object> customActionMap(String key, String title, String summary, String actionId) {
        Map<String, Object> m = new HashMap<>();
        m.put("type", "action");
        m.put("key", key);
        m.put("title", title);
        m.put("summary", summary);
        m.put("enabled", true);
        m.put("customActionId", actionId);
        return m;
    }

    private static Map<String, Object> groupMap(String title, List<Map<String, Object>> items) {
        Map<String, Object> m = new HashMap<>();
        m.put("title", title);
        m.put("items", items);
        return m;
    }

    private static void collectFromGroup(
            PreferenceGroup group,
            PreferenceScreen screen,
            List<Map<String, Object>> groupsOut,
            String[] currentTitle,
            List<Map<String, Object>> currentItems
    ) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference child = group.getPreference(i);
            if (child == null) continue;
            if (child instanceof SectionHeadingPreference) {
                if (!currentItems.isEmpty()) {
                    groupsOut.add(groupMap(currentTitle[0], new ArrayList<>(currentItems)));
                    currentItems.clear();
                }
                CharSequence t = child.getTitle();
                String s = t == null ? "" : t.toString().trim();
                currentTitle[0] = s.isEmpty() ? null : brand(s);
                continue;
            }
            if (child instanceof PreferenceCategory) {
                if (!currentItems.isEmpty()) {
                    groupsOut.add(groupMap(currentTitle[0], new ArrayList<>(currentItems)));
                    currentItems.clear();
                }
                CharSequence t = child.getTitle();
                String s = t == null ? "" : t.toString().trim();
                currentTitle[0] = s.isEmpty() ? null : brand(s);
                collectFromGroup((PreferenceCategory) child, screen, groupsOut, currentTitle, currentItems);
                if (!currentItems.isEmpty()) {
                    groupsOut.add(groupMap(currentTitle[0], new ArrayList<>(currentItems)));
                    currentItems.clear();
                }
                currentTitle[0] = null;
                continue;
            }
            if (child instanceof PreferenceGroup && !(child instanceof PreferenceScreen)) {
                CharSequence t = child.getTitle();
                String s = t == null ? "" : t.toString().trim();
                if (!s.isEmpty()) {
                    if (!currentItems.isEmpty()) {
                        groupsOut.add(groupMap(currentTitle[0], new ArrayList<>(currentItems)));
                        currentItems.clear();
                    }
                    currentTitle[0] = brand(s);
                }
                collectFromGroup((PreferenceGroup) child, screen, groupsOut, currentTitle, currentItems);
                continue;
            }
            String titleText = child.getTitle() == null ? "" : child.getTitle().toString().trim();
            String sumText = child.getSummary() == null ? "" : child.getSummary().toString().trim();
            if (titleText.isEmpty() && sumText.isEmpty()) continue;
            currentItems.add(toItemMap(child, screen));
        }
    }

    public static List<Map<String, Object>> loadSubSection(Activity activity, String subId) {
        ensureLoaded();
        List<Map<String, Object>> groups = new ArrayList<>();

        if ("backup".equals(subId)) {
            List<Map<String, Object>> backupItems = new ArrayList<>();
            backupItems.add(customActionMap(
                    "lume_backup_export",
                    "Export Settings",
                    "Copy or share your current settings as JSON",
                    "BACKUP_EXPORT"
            ));
            backupItems.add(customActionMap(
                    "lume_backup_import",
                    "Import Settings",
                    "Paste exported JSON to restore settings",
                    "BACKUP_IMPORT"
            ));
            if (SettingsBackup.hasUndo(activity)) {
                backupItems.add(customActionMap(
                        "lume_backup_undo",
                        "Undo Last Restore",
                        "Revert the most recent imported backup",
                        "BACKUP_UNDO"
                ));
            }
            groups.add(groupMap("Backup & Restore", backupItems));

            List<Map<String, Object>> resetItems = new ArrayList<>();
            resetItems.add(customActionMap(
                    "lume_backup_reset",
                    "Reset All Patch Settings",
                    "Restore every patch setting back to its default",
                    "BACKUP_RESET"
            ));
            groups.add(groupMap("Reset", resetItems));
            return groups;
        }

        PreferenceScreen screen = createScratchScreen(activity);
        if (screen == null) return groups;

        PreferenceCategory instance = createSubCategory(activity, screen, subId);
        if (instance != null) {
            CharSequence initT = instance.getTitle();
            String initTitle = (initT == null || initT.toString().trim().isEmpty()) ? null : brand(initT.toString().trim());
            String[] titleRef = new String[]{initTitle};
            List<Map<String, Object>> currentItems = new ArrayList<>();
            collectFromGroup(instance, screen, groups, titleRef, currentItems);
            if (screen.getPreferenceCount() > 0) {
                for (int i = 0; i < screen.getPreferenceCount(); i++) {
                    Preference top = screen.getPreference(i);
                    if (top == null || top == instance) continue;
                    if (top instanceof PreferenceGroup) {
                        CharSequence tt = top.getTitle();
                        String ts = tt == null ? "" : tt.toString().trim();
                        if (!ts.isEmpty() && !currentItems.isEmpty()) {
                            groups.add(groupMap(titleRef[0], new ArrayList<>(currentItems)));
                            currentItems.clear();
                        }
                        if (!ts.isEmpty()) titleRef[0] = brand(ts);
                        collectFromGroup((PreferenceGroup) top, screen, groups, titleRef, currentItems);
                    } else {
                        currentItems.add(toItemMap(top, screen));
                    }
                }
            }
            if (!currentItems.isEmpty()) {
                groups.add(groupMap(titleRef[0], currentItems));
            }
        }

        return groups;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean setToggle(String key, SwitchPreference pref, boolean value) {
        try {
            if (key != null && !key.isEmpty()) {
                Setting setting = Setting.getSettingFromPath(key);
                if (setting != null) {
                    setting.save(Boolean.valueOf(value));
                }
            }
            if (pref != null) {
                pref.setChecked(value);
                Preference.OnPreferenceChangeListener listener = pref.getOnPreferenceChangeListener();
                if (listener != null) listener.onPreferenceChange(pref, value);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setChoice(String key, ListPreference pref, String value) {
        try {
            if (key != null && !key.isEmpty()) {
                Setting<?> setting = Setting.getSettingFromPath(key);
                if (setting != null) {
                    Setting.privateSetValueFromString(setting, value);
                }
            }
            if (pref != null) {
                pref.setValue(value);
                Preference.OnPreferenceChangeListener listener = pref.getOnPreferenceChangeListener();
                if (listener != null) listener.onPreferenceChange(pref, value);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean setChecklist(List<String> keys, List<Boolean> values) {
        if (keys == null || values == null || keys.size() != values.size()) return false;
        try {
            for (int i = 0; i < keys.size(); i++) {
                String key = keys.get(i);
                Boolean val = values.get(i);
                Setting setting = Setting.getSettingFromPath(key);
                if (setting != null) {
                    setting.save(val);
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setTextInput(String key, EditTextPreference pref, String value) {
        try {
            if (key != null && !key.isEmpty()) {
                Setting<?> setting = Setting.getSettingFromPath(key);
                if (setting != null) {
                    Setting.privateSetValueFromString(setting, value);
                }
            }
            if (pref != null) {
                if (pref instanceof NumberInputPreference) {
                    ((NumberInputPreference) pref).setValue(value);
                } else {
                    pref.setText(value);
                }
                Preference.OnPreferenceChangeListener listener = pref.getOnPreferenceChangeListener();
                if (listener != null) listener.onPreferenceChange(pref, value);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String exportBackupJson() {
        try {
            ensureLoaded();
            return SettingsBackup.export();
        } catch (Throwable t) {
            return "";
        }
    }

    public static String importBackupJson(Activity activity, String json) {
        try {
            ensureLoaded();
            SettingsBackup.restore(activity, json, true);
            return "OK";
        } catch (Throwable t) {
            String msg = t.getMessage();
            return msg == null || msg.isEmpty() ? t.getClass().getSimpleName() : brand(msg);
        }
    }

    public static String undoBackup(Activity activity) {
        try {
            ensureLoaded();
            SettingsBackup.undo(activity);
            return "OK";
        } catch (Throwable t) {
            String msg = t.getMessage();
            return msg == null || msg.isEmpty() ? t.getClass().getSimpleName() : brand(msg);
        }
    }

    public static String resetAllBackups(Activity activity) {
        try {
            ensureLoaded();
            SettingsBackup.reset(activity);
            return "OK";
        } catch (Throwable t) {
            String msg = t.getMessage();
            return msg == null || msg.isEmpty() ? t.getClass().getSimpleName() : brand(msg);
        }
    }

    public static void triggerAction(Preference pref, PreferenceScreen screen, String customActionId) {
        if (customActionId != null && !customActionId.isEmpty()) {
            // Handled directly inside Lume's Material You UI; never open the legacy settings UI.
            return;
        }
        if (pref == null) return;
        try {
            if (screen != null) {
                Method m = Preference.class.getDeclaredMethod("performClick", PreferenceScreen.class);
                m.setAccessible(true);
                m.invoke(pref, screen);
                return;
            }
        } catch (Throwable ignored) {}
        try {
            Method onClick = Preference.class.getDeclaredMethod("onClick");
            onClick.setAccessible(true);
            onClick.invoke(pref);
        } catch (Throwable ignored) {}
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> buildSearchIndex(Activity activity) {
        ensureLoaded();
        List<Map<String, Object>> hits = new ArrayList<>(256);
        for (Map<String, Object> cat : getAvailableCategories()) {
            List<Map<String, Object>> subs = (List<Map<String, Object>>) cat.get("subSections");
            if (subs == null) continue;
            for (Map<String, Object> sub : subs) {
                String subId = (String) sub.get("id");
                List<Map<String, Object>> groups = loadSubSection(activity, subId);
                for (Map<String, Object> group : groups) {
                    List<Map<String, Object>> items = (List<Map<String, Object>>) group.get("items");
                    if (items == null) continue;
                    for (Map<String, Object> item : items) {
                        Map<String, Object> hit = new HashMap<>();
                        hit.put("category", cat);
                        hit.put("subSection", sub);
                        hit.put("item", item);
                        hits.add(hit);
                    }
                }
            }
        }
        return hits;
    }
}
