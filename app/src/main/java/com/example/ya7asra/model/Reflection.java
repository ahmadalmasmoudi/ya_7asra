package com.example.ya7asra.model;

/**
 * MODEL — Une réflexion ajoutée plus tard à un souvenir.
 * Elle est enregistrée à part : le texte d'origine du souvenir reste intact.
 */
public class Reflection {

    private long id;
    private long memoryId;     // le souvenir auquel elle appartient
    private String content;
    private long createdAt;    // date d'écriture (millisecondes)

    public Reflection() {
    }

    public Reflection(long memoryId, String content, long createdAt) {
        this.memoryId = memoryId;
        this.content = content;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getMemoryId() {
        return memoryId;
    }

    public void setMemoryId(long memoryId) {
        this.memoryId = memoryId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
