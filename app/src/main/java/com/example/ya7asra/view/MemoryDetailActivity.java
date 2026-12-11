package com.example.ya7asra.view;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ya7asra.R;
import com.example.ya7asra.controller.MemoryController;
import com.example.ya7asra.model.LifeLesson;
import com.example.ya7asra.model.Memory;
import com.example.ya7asra.model.Reflection;

import java.util.List;

/**
 * VIEW — Consultation d'un souvenir.
 * Affiche le texte d'origine (jamais modifié), une bannière nostalgique si le souvenir est ancien,
 * les réflexions ajoutées plus tard et les leçons liées. Permet de modifier et de supprimer.
 */
public class MemoryDetailActivity extends AppCompatActivity {

    /** Clé de l'extra qui transmet l'identifiant du souvenir entre les écrans. */
    public static final String EXTRA_MEMORY_ID = "memory_id";

    private MemoryController controller;
    private long memoryId;

    private TextView tvBanner;
    private View photoScroll;
    private LinearLayout photoStrip;
    private TextView tvDetailDate;
    private TextView tvDetailTitle;
    private ImageView ivDetailImportant;
    private TextView tvDetailMeta;
    private TextView tvDetailTags;
    private TextView tvDetailDescription;
    private TextView tvWrittenOn;
    private LinearLayout reflectionContainer;
    private TextView tvNoReflection;
    private EditText etReflection;
    private LinearLayout lessonContainer;
    private EditText etLesson;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_memory_detail);

        controller = new MemoryController(this);
        memoryId = getIntent().getLongExtra(EXTRA_MEMORY_ID, 0);

        tvBanner = findViewById(R.id.tvBanner);
        photoScroll = findViewById(R.id.photoScroll);
        photoStrip = findViewById(R.id.photoStrip);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        ivDetailImportant = findViewById(R.id.ivDetailImportant);
        tvDetailMeta = findViewById(R.id.tvDetailMeta);
        tvDetailTags = findViewById(R.id.tvDetailTags);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        tvWrittenOn = findViewById(R.id.tvWrittenOn);
        reflectionContainer = findViewById(R.id.reflectionContainer);
        tvNoReflection = findViewById(R.id.tvNoReflection);
        etReflection = findViewById(R.id.etReflection);
        lessonContainer = findViewById(R.id.lessonContainer);
        etLesson = findViewById(R.id.etLesson);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnEdit).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MemoryDetailActivity.this, AddEditMemoryActivity.class);
                intent.putExtra(EXTRA_MEMORY_ID, memoryId);
                startActivity(intent);
            }
        });

        findViewById(R.id.btnDelete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDeleteMemory();
            }
        });

        findViewById(R.id.btnAddReflection).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addReflection();
            }
        });

        findViewById(R.id.btnAddLesson).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addLesson();
            }
        });
    }

    /** Recharge le souvenir à chaque retour (par exemple après une modification). */
    @Override
    protected void onResume() {
        super.onResume();
        showMemory();
    }

    @Override
    protected void onDestroy() {
        controller.close();
        super.onDestroy();
    }

    private void showMemory() {
        Memory memory = controller.getMemory(memoryId);
        if (memory == null) {
            finish();   // le souvenir n'existe plus
            return;
        }

        // Bannière nostalgique pour un souvenir ancien
        String banner = controller.getRevisitBanner(memory);
        if (banner != null) {
            tvBanner.setText(banner);
            tvBanner.setVisibility(View.VISIBLE);
        } else {
            tvBanner.setVisibility(View.GONE);
        }

        showPhotos(memory);

        tvDetailDate.setText(controller.formatDate(memory));
        tvDetailTitle.setText(memory.getTitle());
        ivDetailImportant.setVisibility(memory.isImportant() ? View.VISIBLE : View.GONE);
        tvDetailMeta.setText(buildMeta(memory));

        String tags = buildTags(memory.getTags());
        if (tags.isEmpty()) {
            tvDetailTags.setVisibility(View.GONE);
        } else {
            tvDetailTags.setText(tags);
            tvDetailTags.setVisibility(View.VISIBLE);
        }

        String description = memory.getDescription();
        if (description == null || description.isEmpty()) {
            tvDetailDescription.setText(R.string.detail_no_text);
        } else {
            tvDetailDescription.setText(description);
        }
        tvWrittenOn.setText(getString(R.string.detail_written_on,
                controller.formatTimestamp(memory.getCreatedAt())));

        showReflections();
        showLessons();
    }

    private void showPhotos(Memory memory) {
        photoStrip.removeAllViews();
        List<String> paths = memory.getPhotoPaths();
        if (paths.isEmpty()) {
            photoScroll.setVisibility(View.GONE);
            return;
        }
        photoScroll.setVisibility(View.VISIBLE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < paths.size(); i++) {
            View frame = inflater.inflate(R.layout.item_detail_photo, photoStrip, false);
            ImageView ivPhoto = frame.findViewById(R.id.ivDetailPhoto);
            ivPhoto.setImageBitmap(controller.loadThumbnail(paths.get(i), 900));
            frame.setRotation(i % 2 == 0 ? -1.5f : 1.5f);
            photoStrip.addView(frame);
        }
    }

    /** « Famille · Nostalgie » (seulement les informations connues). */
    private String buildMeta(Memory memory) {
        StringBuilder meta = new StringBuilder();
        if (memory.getCategory() != null && !memory.getCategory().isEmpty()) {
            meta.append(memory.getCategory());
        }
        if (memory.getEmotion() != null && !memory.getEmotion().isEmpty()) {
            if (meta.length() > 0) {
                meta.append("  ·  ");
            }
            meta.append(memory.getEmotion());
        }
        return meta.toString();
    }

    /** « plage, été » devient « #plage  #été ». */
    private String buildTags(String tags) {
        if (tags == null) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (String tag : tags.split(",")) {
            String clean = tag.trim();
            if (!clean.isEmpty()) {
                if (result.length() > 0) {
                    result.append("   ");
                }
                result.append("#").append(clean);
            }
        }
        return result.toString();
    }

    // ----- Réflexions -----

    private void showReflections() {
        reflectionContainer.removeAllViews();
        List<Reflection> reflections = controller.getReflections(memoryId);
        tvNoReflection.setVisibility(reflections.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (final Reflection reflection : reflections) {
            View item = inflater.inflate(R.layout.item_reflection, reflectionContainer, false);
            TextView tvDate = item.findViewById(R.id.tvReflectionDate);
            TextView tvText = item.findViewById(R.id.tvReflectionText);
            tvDate.setText(getString(R.string.date_on,
                    controller.formatTimestamp(reflection.getCreatedAt())));
            tvText.setText(reflection.getContent());

            item.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmDeleteReflection(reflection);
                    return true;
                }
            });
            reflectionContainer.addView(item);
        }
    }

    private void addReflection() {
        long id = controller.addReflection(memoryId, etReflection.getText().toString());
        if (id == -1) {
            Toast.makeText(this, R.string.error_empty_text, Toast.LENGTH_SHORT).show();
            return;
        }
        etReflection.setText("");
        showReflections();
        Toast.makeText(this, R.string.toast_reflection_saved, Toast.LENGTH_SHORT).show();
    }

    private void confirmDeleteReflection(final Reflection reflection) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_reflection_title)
                .setMessage(R.string.delete_small_message)
                .setPositiveButton(R.string.erase, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        controller.deleteReflection(reflection.getId());
                        showReflections();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ----- Leçons liées à ce souvenir -----

    private void showLessons() {
        lessonContainer.removeAllViews();
        List<LifeLesson> lessons = controller.getLessonsFor(memoryId);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (final LifeLesson lesson : lessons) {
            View item = inflater.inflate(R.layout.item_lesson, lessonContainer, false);
            TextView tvText = item.findViewById(R.id.tvLessonText);
            TextView tvSource = item.findViewById(R.id.tvLessonSource);
            TextView tvDate = item.findViewById(R.id.tvLessonDate);
            tvText.setText(lesson.getContent());
            tvSource.setVisibility(View.GONE);   // on est déjà dans le souvenir d'origine
            tvDate.setText(controller.formatTimestamp(lesson.getCreatedAt()));

            item.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmDeleteLesson(lesson);
                    return true;
                }
            });
            lessonContainer.addView(item);
        }
    }

    private void addLesson() {
        long id = controller.addLesson(etLesson.getText().toString(), memoryId);
        if (id == -1) {
            Toast.makeText(this, R.string.error_empty_text, Toast.LENGTH_SHORT).show();
            return;
        }
        etLesson.setText("");
        showLessons();
        Toast.makeText(this, R.string.toast_lesson_saved, Toast.LENGTH_SHORT).show();
    }

    private void confirmDeleteLesson(final LifeLesson lesson) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_lesson_title)
                .setMessage(R.string.delete_small_message)
                .setPositiveButton(R.string.erase, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        controller.deleteLesson(lesson.getId());
                        showLessons();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ----- Suppression du souvenir -----

    /** Boîte de dialogue de confirmation (hors cours : AlertDialog). */
    private void confirmDeleteMemory() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete_confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        controller.deleteMemory(memoryId);
                        Toast.makeText(MemoryDetailActivity.this, R.string.toast_deleted,
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
