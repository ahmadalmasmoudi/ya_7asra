package com.example.ya7asra.view;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ya7asra.R;
import com.example.ya7asra.controller.MemoryController;
import com.example.ya7asra.model.LifeLesson;
import com.example.ya7asra.model.Memory;

import java.util.List;

/**
 * VIEW — Toutes les leçons personnelles.
 * On peut ajouter une pensée libre ; une leçon tirée d'un souvenir ouvre ce souvenir quand on la touche.
 */
public class LessonsActivity extends AppCompatActivity {

    private MemoryController controller;
    private EditText etNewLesson;
    private LinearLayout lessonsContainer;
    private TextView tvLessonsEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lessons);

        controller = new MemoryController(this);
        etNewLesson = findViewById(R.id.etNewLesson);
        lessonsContainer = findViewById(R.id.lessonsContainer);
        tvLessonsEmpty = findViewById(R.id.tvLessonsEmpty);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnAddLesson).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addFreeLesson();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        showLessons();
    }

    @Override
    protected void onDestroy() {
        controller.close();
        super.onDestroy();
    }

    private void addFreeLesson() {
        long id = controller.addLesson(etNewLesson.getText().toString(), null);
        if (id == -1) {
            Toast.makeText(this, R.string.error_empty_text, Toast.LENGTH_SHORT).show();
            return;
        }
        etNewLesson.setText("");
        showLessons();
        Toast.makeText(this, R.string.toast_lesson_saved, Toast.LENGTH_SHORT).show();
    }

    private void showLessons() {
        lessonsContainer.removeAllViews();
        List<LifeLesson> lessons = controller.getAllLessons();
        tvLessonsEmpty.setVisibility(lessons.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (final LifeLesson lesson : lessons) {
            View item = inflater.inflate(R.layout.item_lesson, lessonsContainer, false);
            TextView tvText = item.findViewById(R.id.tvLessonText);
            TextView tvSource = item.findViewById(R.id.tvLessonSource);
            TextView tvDate = item.findViewById(R.id.tvLessonDate);

            tvText.setText(lesson.getContent());
            tvDate.setText(controller.formatTimestamp(lesson.getCreatedAt()));

            // Leçon liée : on affiche le titre du souvenir, et un clic ouvre ce souvenir.
            Memory source = null;
            if (lesson.isLinked()) {
                source = controller.getMemory(lesson.getMemoryId());
            }
            if (source != null) {
                tvSource.setText(getString(R.string.lesson_from, source.getTitle()));
                final long memoryId = source.getId();
                item.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(LessonsActivity.this, MemoryDetailActivity.class);
                        intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, memoryId);
                        startActivity(intent);
                    }
                });
            } else {
                tvSource.setText(R.string.lesson_free);
            }

            item.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmDeleteLesson(lesson);
                    return true;
                }
            });
            lessonsContainer.addView(item);
        }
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
}
