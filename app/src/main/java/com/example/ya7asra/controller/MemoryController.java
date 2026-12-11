package com.example.ya7asra.controller;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import com.example.ya7asra.R;
import com.example.ya7asra.database.DBHelper;
import com.example.ya7asra.model.LifeLesson;
import com.example.ya7asra.model.Memory;
import com.example.ya7asra.model.Reflection;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * CONTROLLER — Le lien entre les écrans (Activities) et les données (DBHelper, Memory…).
 *
 * Les Activities ne touchent jamais directement la base : elles demandent au Controller,
 * qui applique les règles (validation, filtres, choix d'un souvenir à revisiter…)
 * puis appelle DBHelper.
 */
public class MemoryController {

    private static final long ONE_YEAR_MS = 365L * 24 * 60 * 60 * 1000;

    private final DBHelper db;
    private final Context context;
    private final Random random = new Random();

    public MemoryController(Context context) {
        // Le contexte de l'application vit aussi longtemps que l'application (pas de fuite d'Activity).
        this.context = context.getApplicationContext();
        this.db = new DBHelper(this.context);
    }

    // =====================================================================
    // Souvenirs
    // =====================================================================

    /**
     * Vérifie un souvenir avant l'enregistrement.
     * @return un message d'erreur à afficher, ou null si tout est correct
     */
    public String validate(Memory memory) {
        if (memory.getTitle() == null || memory.getTitle().trim().isEmpty()) {
            return context.getString(R.string.error_title);
        }

        Integer year = memory.getYear();
        int month = memory.getMonth();
        int day = memory.getDay();

        // Date inconnue : c'est accepté, sauf si un jour ou un mois est donné sans l'année.
        if (year == null) {
            if (month > 0 || day > 0) {
                return context.getString(R.string.error_need_year);
            }
            return null;
        }

        Calendar today = Calendar.getInstance();
        int currentYear = today.get(Calendar.YEAR);
        int currentMonth = today.get(Calendar.MONTH) + 1;   // Calendar compte les mois à partir de 0
        int currentDay = today.get(Calendar.DAY_OF_MONTH);

        if (year < 1900 || year > currentYear) {
            return context.getString(R.string.error_year, currentYear);
        }
        if (day > 0 && month == 0) {
            return context.getString(R.string.error_day_without_month);
        }
        if (day > 0) {
            Calendar calendar = Calendar.getInstance();
            calendar.clear();
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month - 1);
            int lastDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
            if (day > lastDay) {
                return context.getString(R.string.error_day);
            }
        }
        // Un souvenir ne peut pas être dans le futur.
        if (year == currentYear) {
            if (month > currentMonth || (month == currentMonth && day > currentDay)) {
                return context.getString(R.string.error_future);
            }
        }
        return null;
    }

    /**
     * Enregistre un nouveau souvenir (id = 0) ou met à jour un souvenir existant.
     * memory.getPhotoPaths() contient la liste finale des photos (déjà copiées dans l'application).
     * @return l'identifiant du souvenir, ou -1 en cas d'échec
     */
    public long saveMemory(Memory memory) {
        long now = System.currentTimeMillis();
        memory.setUpdatedAt(now);
        long id;

        if (memory.getId() == 0) {
            memory.setCreatedAt(now);
            id = db.insertMemory(memory);
            if (id == -1) {
                return -1;
            }
            memory.setId(id);
        } else {
            id = memory.getId();
            // Les photos retirées pendant la modification sont effacées du téléphone.
            List<String> oldPaths = db.getPhotos(id);
            for (String path : oldPaths) {
                if (!memory.getPhotoPaths().contains(path)) {
                    discardPhoto(path);
                }
            }
            db.updateMemory(memory);
            db.deletePhotosOfMemory(id);
        }

        List<String> paths = memory.getPhotoPaths();
        for (int i = 0; i < paths.size(); i++) {
            db.insertPhoto(id, paths.get(i), i);
        }
        return id;
    }

    /** Supprime un souvenir, ses fichiers photo et ses réflexions. */
    public void deleteMemory(long id) {
        for (String path : db.getPhotos(id)) {
            discardPhoto(path);
        }
        db.deleteMemory(id);
    }

    public Memory getMemory(long id) {
        return db.getMemoryById(id);
    }

    public List<Memory> getRecent(int limit) {
        return db.getRecentMemories(limit);
    }

    public List<Memory> getImportant() {
        return db.getImportantMemories();
    }

    /** Souvenirs pour la timeline : asc = du plus ancien au plus récent. */
    public List<Memory> getTimeline(boolean asc) {
        return db.getAllMemories(asc);
    }

    /**
     * Recherche et filtres. Chaque critère vide ou null est ignoré.
     * Le Controller traduit les critères en condition SQL avec des « ? » (comme le cours, page 164),
     * puis DBHelper exécute la requête.
     */
    public List<Memory> search(String keyword, String category, String emotion,
                               Integer yearFrom, Integer yearTo, boolean onlyImportant) {
        StringBuilder where = new StringBuilder();
        List<String> args = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            addCondition(where, "(title LIKE ? OR description LIKE ? OR tags LIKE ?)");
            String pattern = "%" + keyword.trim() + "%";
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }
        if (category != null) {
            addCondition(where, "category = ?");
            args.add(category);
        }
        if (emotion != null) {
            addCondition(where, "emotion = ?");
            args.add(emotion);
        }
        if (yearFrom != null) {
            addCondition(where, "year >= ?");
            args.add(String.valueOf(yearFrom));
        }
        if (yearTo != null) {
            addCondition(where, "year <= ?");
            args.add(String.valueOf(yearTo));
        }
        if (onlyImportant) {
            addCondition(where, "is_important = 1");
        }

        return db.searchMemories(where.toString(), args.toArray(new String[0]));
    }

    /** Ajoute « AND » entre deux conditions. */
    private void addCondition(StringBuilder where, String condition) {
        if (where.length() > 0) {
            where.append(" AND ");
        }
        where.append(condition);
    }

    /**
     * Choisit au hasard un souvenir ancien : sa date remonte à au moins un an,
     * ou il a été écrit il y a au moins un an.
     * @return le souvenir choisi, ou null s'il n'y a aucun souvenir ancien
     */
    public Memory pickMemoryToRevisit() {
        long now = System.currentTimeMillis();
        List<Memory> oldMemories = new ArrayList<>();
        for (Memory memory : db.getAllMemories(true)) {
            boolean oldDate = memory.getYearsAgo() >= 1;
            boolean writtenLongAgo = now - memory.getCreatedAt() >= ONE_YEAR_MS;
            if (oldDate || writtenLongAgo) {
                oldMemories.add(memory);
            }
        }
        if (oldMemories.isEmpty()) {
            return null;
        }
        return oldMemories.get(random.nextInt(oldMemories.size()));
    }

    /** Date d'un souvenir prête à afficher : « 14 mars 2019 », « Vers 2008 », « Date inconnue »… */
    public String formatDate(Memory memory) {
        if (!memory.hasDate()) {
            return context.getString(R.string.date_unknown);
        }
        String[] months = context.getResources().getStringArray(R.array.month_names);
        String date = memory.getFormattedDate(months);
        if (memory.isApproximate()) {
            return context.getString(R.string.date_approx, date);
        }
        return date;
    }

    /** Transforme une date en millisecondes en texte : « 19 novembre 2026 ». */
    public String formatTimestamp(long time) {
        SimpleDateFormat format = new SimpleDateFormat("d MMMM yyyy", Locale.FRENCH);
        return format.format(new Date(time));
    }

    // =====================================================================
    // Photos (cours, chapitre 4 : fichiers internes)
    // =====================================================================

    /**
     * Copie une photo choisie dans la galerie vers le stockage interne de l'application
     * (openFileOutput, comme dans le cours). Ainsi la photo reste disponible même si
     * l'original est supprimé de la galerie.
     * @return le chemin du fichier copié, ou null en cas d'erreur
     */
    public String copyPhotoToApp(Uri uri) {
        String fileName = "photo_" + System.currentTimeMillis() + "_" + random.nextInt(100000) + ".jpg";
        try {
            InputStream input = context.getContentResolver().openInputStream(uri);
            if (input == null) {
                return null;
            }
            FileOutputStream output = context.openFileOutput(fileName, Context.MODE_PRIVATE);
            byte[] buffer = new byte[8192];
            int length;
            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }
            input.close();
            output.close();
            return new File(context.getFilesDir(), fileName).getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Charge une photo en version réduite pour l'afficher sans saturer la mémoire.
     * (Hors cours : BitmapFactory et ExifInterface.)
     * @param maxSize taille approximative voulue en pixels
     */
    public Bitmap loadThumbnail(String path, int maxSize) {
        if (path == null || !new File(path).exists()) {
            return null;
        }
        // 1. Lire seulement les dimensions de l'image.
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        // 2. Choisir un facteur de réduction (1, 2, 4, 8…).
        int sample = 1;
        while (options.outWidth / (sample * 2) >= maxSize
                && options.outHeight / (sample * 2) >= maxSize) {
            sample *= 2;
        }

        // 3. Charger l'image réduite.
        options.inJustDecodeBounds = false;
        options.inSampleSize = sample;
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap == null) {
            return null;
        }

        // 4. Redresser les photos prises en mode portrait.
        int degrees = readRotation(path);
        if (degrees == 0) {
            return bitmap;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    /** Lit l'orientation enregistrée par l'appareil photo dans le fichier. */
    private int readRotation(String path) {
        try {
            ExifInterface exif = new ExifInterface(path);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) {
                return 90;
            }
            if (orientation == ExifInterface.ORIENTATION_ROTATE_180) {
                return 180;
            }
            if (orientation == ExifInterface.ORIENTATION_ROTATE_270) {
                return 270;
            }
        } catch (IOException e) {
            return 0;
        }
        return 0;
    }

    /** Efface un fichier photo de l'application. */
    public void discardPhoto(String path) {
        if (path != null) {
            File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        }
    }

    // =====================================================================
    // Réflexions et leçons
    // =====================================================================

    /** Ajoute une réflexion. Le texte d'origine du souvenir n'est pas modifié. */
    public long addReflection(long memoryId, String text) {
        if (text == null || text.trim().isEmpty()) {
            return -1;
        }
        Reflection reflection = new Reflection(memoryId, text.trim(), System.currentTimeMillis());
        return db.insertReflection(reflection);
    }

    public List<Reflection> getReflections(long memoryId) {
        return db.getReflections(memoryId);
    }

    public void deleteReflection(long id) {
        db.deleteReflection(id);
    }

    /** Ajoute une leçon. memoryId = null pour une pensée libre. */
    public long addLesson(String text, Long memoryId) {
        if (text == null || text.trim().isEmpty()) {
            return -1;
        }
        LifeLesson lesson = new LifeLesson(text.trim(), memoryId, System.currentTimeMillis());
        return db.insertLesson(lesson);
    }

    public List<LifeLesson> getAllLessons() {
        return db.getAllLessons();
    }

    public List<LifeLesson> getLessonsFor(long memoryId) {
        return db.getLessonsForMemory(memoryId);
    }

    public void deleteLesson(long id) {
        db.deleteLesson(id);
    }

    // =====================================================================
    // Phrases nostalgiques
    // =====================================================================

    /** Une des phrases de R.array.daily_phrases, qui change chaque jour. */
    public String getPhraseOfTheDay() {
        String[] phrases = context.getResources().getStringArray(R.array.daily_phrases);
        int dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        return phrases[dayOfYear % phrases.length];
    }

    /**
     * Phrase affichée en haut d'un souvenir ancien, ou null pour un souvenir récent.
     * Priorité au temps écoulé depuis l'écriture, sinon au temps écoulé depuis le souvenir.
     */
    public String getRevisitBanner(Memory memory) {
        long writtenYears = (System.currentTimeMillis() - memory.getCreatedAt()) / ONE_YEAR_MS;
        if (writtenYears >= 1) {
            if (writtenYears == 1) {
                return context.getString(R.string.banner_written_one);
            }
            return context.getString(R.string.banner_written_many, (int) writtenYears);
        }

        int years = memory.getYearsAgo();
        if (years >= 1) {
            if (years == 1) {
                return context.getString(R.string.banner_years_one);
            }
            return context.getString(R.string.banner_years_many, years);
        }
        return null;
    }

    /** Ferme la base. Appelé dans onDestroy() des Activities (cours, cycle de vie). */
    public void close() {
        db.close();
    }
}
