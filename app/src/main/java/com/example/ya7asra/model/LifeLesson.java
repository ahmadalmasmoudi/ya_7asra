package com.example.ya7asra.model;

/**
 * MODEL — Une leçon personnelle.
 * Elle peut être tirée d'un souvenir (memoryId renseigné) ou être une pensée libre (memoryId = null).
 */
public class LifeLesson {

    private long id;
    private String content;
    private Long memoryId;     // null = leçon libre
    private long createdAt;

    public LifeLesson() {
    }

    public LifeLesson(String content, Long memoryId, long createdAt) {
        this.content = content;
        this.memoryId = memoryId;
        this.createdAt = createdAt;
    }

    /** Vrai si la leçon est liée à un souvenir. */
    public boolean isLinked() {
        return memoryId != null;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getMemoryId() {
        return memoryId;
    }

    public void setMemoryId(Long memoryId) {
        this.memoryId = memoryId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
