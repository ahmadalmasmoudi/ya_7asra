package com.example.ya7asra.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.ya7asra.model.LifeLesson;
import com.example.ya7asra.model.Memory;
import com.example.ya7asra.model.Reflection;

import java.util.ArrayList;
import java.util.List;

/**
 * MODEL (persistance) — Gestion de la base SQLite (cours, chapitre 4 : Base de données).
 *
 * DBHelper hérite de SQLiteOpenHelper :
 *   - onCreate()  crée les 4 tables au premier lancement ;
 *   - onUpgrade() recrée les tables si la version de la base change ;
 *   - les autres méthodes font le CRUD avec ContentValues, insert, rawQuery + Cursor, update et delete.
 *
 * C'est la seule classe du projet qui écrit du SQL ou touche à la base.
 */
public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "ya7asra.db";
    private static final int DB_VERSION = 1;

    private static final String T_MEMORIES = "memories";
    private static final String T_PHOTOS = "memory_photos";
    private static final String T_REFLECTIONS = "reflections";
    private static final String T_LESSONS = "lessons";

    // Ordre chronologique. (year IS NULL) vaut 0 ou 1 : les dates inconnues sont toujours à la fin.
    private static final String ORDER_OLDEST_FIRST =
            " ORDER BY (year IS NULL), year ASC, month ASC, day ASC, created_at ASC";
    private static final String ORDER_NEWEST_FIRST =
            " ORDER BY (year IS NULL), year DESC, month DESC, day DESC, created_at DESC";

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // =====================================================================
    // Création et mise à jour de la base
    // =====================================================================

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_MEMORIES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "description TEXT, "
                + "year INTEGER, "
                + "month INTEGER DEFAULT 0, "
                + "day INTEGER DEFAULT 0, "
                + "is_approximate INTEGER DEFAULT 0, "
                + "emotion TEXT, "
                + "category TEXT, "
                + "tags TEXT, "
                + "is_important INTEGER DEFAULT 0, "
                + "created_at INTEGER, "
                + "updated_at INTEGER)");

        db.execSQL("CREATE TABLE " + T_PHOTOS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "memory_id INTEGER NOT NULL, "
                + "file_path TEXT NOT NULL, "
                + "position INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_REFLECTIONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "memory_id INTEGER NOT NULL, "
                + "content TEXT NOT NULL, "
                + "created_at INTEGER)");

        db.execSQL("CREATE TABLE " + T_LESSONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "content TEXT NOT NULL, "
                + "memory_id INTEGER, "
                + "created_at INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + T_MEMORIES);
        db.execSQL("DROP TABLE IF EXISTS " + T_PHOTOS);
        db.execSQL("DROP TABLE IF EXISTS " + T_REFLECTIONS);
        db.execSQL("DROP TABLE IF EXISTS " + T_LESSONS);
        onCreate(db);
    }

    // =====================================================================
    // Souvenirs : CREATE, UPDATE, DELETE
    // =====================================================================

    /** Insère un souvenir et renvoie son identifiant (ou -1 en cas d'erreur). */
    public long insertMemory(Memory memory) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(T_MEMORIES, null, toContentValues(memory));
    }

    /** Met à jour un souvenir existant et renvoie le nombre de lignes modifiées. */
    public int updateMemory(Memory memory) {
        SQLiteDatabase db = getWritableDatabase();
        return db.update(T_MEMORIES, toContentValues(memory),
                "id=?", new String[]{String.valueOf(memory.getId())});
    }

    /**
     * Supprime un souvenir, ses photos et ses réflexions.
     * Ses leçons sont gardées mais ne sont plus liées à lui (memory_id passe à NULL).
     * SQLite ne vérifie pas les clés étrangères par défaut : on gère donc ces liens ici.
     */
    public void deleteMemory(long id) {
        SQLiteDatabase db = getWritableDatabase();
        String[] args = {String.valueOf(id)};

        db.delete(T_PHOTOS, "memory_id=?", args);
        db.delete(T_REFLECTIONS, "memory_id=?", args);

        ContentValues unlink = new ContentValues();
        unlink.putNull("memory_id");
        db.update(T_LESSONS, unlink, "memory_id=?", args);

        db.delete(T_MEMORIES, "id=?", args);
    }

    // =====================================================================
    // Souvenirs : READ
    // =====================================================================

    /** Renvoie un souvenir avec ses photos, ou null s'il n'existe pas. */
    public Memory getMemoryById(long id) {
        List<Memory> list = readMemories("SELECT * FROM " + T_MEMORIES + " WHERE id=?",
                new String[]{String.valueOf(id)});
        if (list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    /** Tous les souvenirs dans l'ordre chronologique (asc = du plus ancien au plus récent). */
    public List<Memory> getAllMemories(boolean asc) {
        String order = asc ? ORDER_OLDEST_FIRST : ORDER_NEWEST_FIRST;
        return readMemories("SELECT * FROM " + T_MEMORIES + order, null);
    }

    /** Les souvenirs qui comptent, du plus récent au plus ancien. */
    public List<Memory> getImportantMemories() {
        return readMemories("SELECT * FROM " + T_MEMORIES + " WHERE is_important=1"
                + ORDER_NEWEST_FIRST, null);
    }

    /** Les n derniers souvenirs écrits (accueil). */
    public List<Memory> getRecentMemories(int n) {
        return readMemories("SELECT * FROM " + T_MEMORIES
                + " ORDER BY created_at DESC LIMIT " + n, null);
    }

    /**
     * Recherche avec une condition préparée par le Controller.
     * @param where condition SQL avec des « ? », par exemple "category = ? AND year >= ?"
     *              (vide ou null = aucun filtre)
     * @param args  valeurs qui remplacent les « ? » dans l'ordre
     */
    public List<Memory> searchMemories(String where, String[] args) {
        String sql = "SELECT * FROM " + T_MEMORIES;
        if (where != null && !where.isEmpty()) {
            sql += " WHERE " + where;
        }
        return readMemories(sql + ORDER_NEWEST_FIRST, args);
    }

    // =====================================================================
    // Photos
    // =====================================================================

    /** Enregistre le chemin d'une photo. position 0 = photo de couverture. */
    public long insertPhoto(long memoryId, String path, int position) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("memory_id", memoryId);
        values.put("file_path", path);
        values.put("position", position);
        return db.insert(T_PHOTOS, null, values);
    }

    /** Les chemins des photos d'un souvenir, dans l'ordre. */
    public List<String> getPhotos(long memoryId) {
        List<String> paths = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT file_path FROM " + T_PHOTOS
                        + " WHERE memory_id=? ORDER BY position ASC",
                new String[]{String.valueOf(memoryId)});
        while (cursor.moveToNext()) {
            paths.add(cursor.getString(0));
        }
        cursor.close();
        return paths;
    }

    /** Efface les lignes de photos d'un souvenir (les fichiers sont effacés par le Controller). */
    public void deletePhotosOfMemory(long memoryId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(T_PHOTOS, "memory_id=?", new String[]{String.valueOf(memoryId)});
    }

    // =====================================================================
    // Réflexions
    // =====================================================================

    public long insertReflection(Reflection reflection) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("memory_id", reflection.getMemoryId());
        values.put("content", reflection.getContent());
        values.put("created_at", reflection.getCreatedAt());
        return db.insert(T_REFLECTIONS, null, values);
    }

    /** Les réflexions d'un souvenir, de la plus ancienne à la plus récente. */
    public List<Reflection> getReflections(long memoryId) {
        List<Reflection> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + T_REFLECTIONS
                        + " WHERE memory_id=? ORDER BY created_at ASC",
                new String[]{String.valueOf(memoryId)});
        while (cursor.moveToNext()) {
            Reflection r = new Reflection();
            r.setId(cursor.getLong(cursor.getColumnIndexOrThrow("id")));
            r.setMemoryId(cursor.getLong(cursor.getColumnIndexOrThrow("memory_id")));
            r.setContent(cursor.getString(cursor.getColumnIndexOrThrow("content")));
            r.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow("created_at")));
            list.add(r);
        }
        cursor.close();
        return list;
    }

    public void deleteReflection(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(T_REFLECTIONS, "id=?", new String[]{String.valueOf(id)});
    }

    // =====================================================================
    // Leçons
    // =====================================================================

    public long insertLesson(LifeLesson lesson) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("content", lesson.getContent());
        if (lesson.getMemoryId() == null) {
            values.putNull("memory_id");
        } else {
            values.put("memory_id", lesson.getMemoryId());
        }
        values.put("created_at", lesson.getCreatedAt());
        return db.insert(T_LESSONS, null, values);
    }

    /** Toutes les leçons, de la plus récente à la plus ancienne. */
    public List<LifeLesson> getAllLessons() {
        return readLessons("SELECT * FROM " + T_LESSONS + " ORDER BY created_at DESC", null);
    }

    /** Les leçons tirées d'un souvenir. */
    public List<LifeLesson> getLessonsForMemory(long memoryId) {
        return readLessons("SELECT * FROM " + T_LESSONS
                        + " WHERE memory_id=? ORDER BY created_at ASC",
                new String[]{String.valueOf(memoryId)});
    }

    public void deleteLesson(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(T_LESSONS, "id=?", new String[]{String.valueOf(id)});
    }

    // =====================================================================
    // Méthodes privées : conversion entre objets Java et lignes de la base
    // =====================================================================

    /** Prépare les valeurs d'un souvenir pour insert ou update. */
    private ContentValues toContentValues(Memory memory) {
        ContentValues values = new ContentValues();
        values.put("title", memory.getTitle());
        values.put("description", memory.getDescription());
        if (memory.getYear() == null) {
            values.putNull("year");
        } else {
            values.put("year", memory.getYear());
        }
        values.put("month", memory.getMonth());
        values.put("day", memory.getDay());
        values.put("is_approximate", memory.isApproximate() ? 1 : 0);
        values.put("emotion", memory.getEmotion());
        values.put("category", memory.getCategory());
        values.put("tags", memory.getTags());
        values.put("is_important", memory.isImportant() ? 1 : 0);
        values.put("created_at", memory.getCreatedAt());
        values.put("updated_at", memory.getUpdatedAt());
        return values;
    }

    /** Exécute une requête SELECT sur memories et renvoie les souvenirs avec leurs photos. */
    private List<Memory> readMemories(String sql, String[] args) {
        List<Memory> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(sql, args);
        while (cursor.moveToNext()) {
            list.add(cursorToMemory(cursor));
        }
        cursor.close();

        // Les photos sont lues après la fermeture du curseur principal.
        for (Memory memory : list) {
            memory.setPhotoPaths(getPhotos(memory.getId()));
        }
        return list;
    }

    /** Transforme la ligne courante du Cursor en objet Memory. */
    private Memory cursorToMemory(Cursor c) {
        Memory m = new Memory();
        m.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        m.setTitle(c.getString(c.getColumnIndexOrThrow("title")));
        m.setDescription(c.getString(c.getColumnIndexOrThrow("description")));

        int yearIndex = c.getColumnIndexOrThrow("year");
        if (c.isNull(yearIndex)) {
            m.setYear(null);
        } else {
            m.setYear(c.getInt(yearIndex));
        }

        m.setMonth(c.getInt(c.getColumnIndexOrThrow("month")));
        m.setDay(c.getInt(c.getColumnIndexOrThrow("day")));
        m.setApproximate(c.getInt(c.getColumnIndexOrThrow("is_approximate")) == 1);
        m.setEmotion(c.getString(c.getColumnIndexOrThrow("emotion")));
        m.setCategory(c.getString(c.getColumnIndexOrThrow("category")));
        m.setTags(c.getString(c.getColumnIndexOrThrow("tags")));
        m.setImportant(c.getInt(c.getColumnIndexOrThrow("is_important")) == 1);
        m.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        m.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
        return m;
    }

    /** Exécute une requête SELECT sur lessons. */
    private List<LifeLesson> readLessons(String sql, String[] args) {
        List<LifeLesson> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(sql, args);
        while (cursor.moveToNext()) {
            LifeLesson lesson = new LifeLesson();
            lesson.setId(cursor.getLong(cursor.getColumnIndexOrThrow("id")));
            lesson.setContent(cursor.getString(cursor.getColumnIndexOrThrow("content")));
            int memoryIndex = cursor.getColumnIndexOrThrow("memory_id");
            if (cursor.isNull(memoryIndex)) {
                lesson.setMemoryId(null);
            } else {
                lesson.setMemoryId(cursor.getLong(memoryIndex));
            }
            lesson.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow("created_at")));
            list.add(lesson);
        }
        cursor.close();
        return list;
    }
}
