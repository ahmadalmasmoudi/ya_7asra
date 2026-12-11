package com.example.ya7asra.model;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * MODEL — Un souvenir.
 *
 * La date est facultative et peut être partielle :
 *   - year  = null  -> date inconnue
 *   - month = 0     -> mois inconnu (1 à 12 sinon)
 *   - day   = 0     -> jour inconnu (1 à 31 sinon)
 * Cette classe ne connaît ni l'écran ni la base de données : elle contient seulement les données.
 */
public class Memory {

    private long id;                 // 0 tant que le souvenir n'est pas enregistré
    private String title;
    private String description;      // texte d'origine, jamais modifié par une réflexion
    private Integer year;
    private int month;
    private int day;
    private boolean approximate;
    private String emotion;
    private String category;
    private String tags;             // mots séparés par des virgules : "plage, été, cousins"
    private boolean important;       // « souvenir qui compte »
    private long createdAt;          // date d'écriture (millisecondes)
    private long updatedAt;
    private List<String> photoPaths = new ArrayList<>();

    public Memory() {
    }

    /** Vrai si au moins l'année est connue. */
    public boolean hasDate() {
        return year != null;
    }

    /**
     * Date lisible, par exemple « 14 mars 2019 », « mars 2019 » ou « 2019 ».
     * @param months les 12 noms de mois (ressource R.array.month_names)
     * @return la date, ou une chaîne vide si elle est inconnue
     */
    public String getFormattedDate(String[] months) {
        if (year == null) {
            return "";
        }
        StringBuilder date = new StringBuilder();
        if (month >= 1 && month <= 12) {
            if (day > 0) {
                date.append(day == 1 ? "1er" : String.valueOf(day)).append(" ");
            }
            date.append(months[month - 1]).append(" ");
        }
        date.append(year);
        return date.toString();
    }

    /** Nombre d'années écoulées depuis le souvenir, ou -1 si la date est inconnue. */
    public int getYearsAgo() {
        if (year == null) {
            return -1;
        }
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        return currentYear - year;
    }

    /** Chemin de la première photo, utilisée comme couverture, ou null s'il n'y a pas de photo. */
    public String getCoverPhoto() {
        if (photoPaths == null || photoPaths.isEmpty()) {
            return null;
        }
        return photoPaths.get(0);
    }

    // ----- Getters et setters -----

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public int getDay() {
        return day;
    }

    public void setDay(int day) {
        this.day = day;
    }

    public boolean isApproximate() {
        return approximate;
    }

    public void setApproximate(boolean approximate) {
        this.approximate = approximate;
    }

    public String getEmotion() {
        return emotion;
    }

    public void setEmotion(String emotion) {
        this.emotion = emotion;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public boolean isImportant() {
        return important;
    }

    public void setImportant(boolean important) {
        this.important = important;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<String> getPhotoPaths() {
        return photoPaths;
    }

    public void setPhotoPaths(List<String> photoPaths) {
        this.photoPaths = photoPaths;
    }
}
