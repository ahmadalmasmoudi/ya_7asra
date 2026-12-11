package com.example.ya7asra.view;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ya7asra.R;
import com.example.ya7asra.controller.MemoryController;
import com.example.ya7asra.model.Memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * VIEW — Deux façons de parcourir les souvenirs, selon le mode reçu dans l'Intent :
 *   - MODE_TIMELINE : la chronologie, groupée par année, avec les dates inconnues à la fin ;
 *   - MODE_CORE     : « Les souvenirs qui comptent », une grille de Polaroïds.
 * Chaque mode a son propre layout XML, choisi dans onCreate().
 */
public class TimelineActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String MODE_TIMELINE = "timeline";
    public static final String MODE_CORE = "core";

    private MemoryController controller;
    private boolean coreMode;
    private boolean oldestFirst = true;

    private LinearLayout container;
    private TextView tvEmpty;
    private TextView tvOrderLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        coreMode = MODE_CORE.equals(getIntent().getStringExtra(EXTRA_MODE));
        if (coreMode) {
            setContentView(R.layout.activity_core_memories);
            container = findViewById(R.id.coreGrid);
            tvEmpty = findViewById(R.id.tvCoreEmpty);
        } else {
            setContentView(R.layout.activity_timeline);
            container = findViewById(R.id.timelineContainer);
            tvEmpty = findViewById(R.id.tvTimelineEmpty);
            tvOrderLabel = findViewById(R.id.tvOrderLabel);

            findViewById(R.id.btnOrder).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    oldestFirst = !oldestFirst;
                    showTimeline();
                }
            });
        }

        controller = new MemoryController(this);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (coreMode) {
            showCoreMemories();
        } else {
            showTimeline();
        }
    }

    @Override
    protected void onDestroy() {
        controller.close();
        super.onDestroy();
    }

    private void openMemory(long memoryId) {
        Intent intent = new Intent(this, MemoryDetailActivity.class);
        intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, memoryId);
        startActivity(intent);
    }

    // =====================================================================
    // Mode timeline
    // =====================================================================

    private void showTimeline() {
        container.removeAllViews();
        tvOrderLabel.setText(oldestFirst ? R.string.order_old_first : R.string.order_new_first);

        List<Memory> memories = controller.getTimeline(oldestFirst);
        tvEmpty.setVisibility(memories.isEmpty() ? View.VISIBLE : View.GONE);

        // On sépare les souvenirs datés de ceux dont la date est inconnue.
        List<Memory> dated = new ArrayList<>();
        List<Memory> undated = new ArrayList<>();
        for (Memory memory : memories) {
            if (memory.hasDate()) {
                dated.add(memory);
            } else {
                undated.add(memory);
            }
        }

        LayoutInflater inflater = LayoutInflater.from(this);

        // Un en-tête à chaque nouvelle année, puis les souvenirs de cette année.
        Integer currentYear = null;
        for (Memory memory : dated) {
            if (!memory.getYear().equals(currentYear)) {
                currentYear = memory.getYear();
                int count = countMemoriesOfYear(dated, currentYear);
                String countText = (count == 1)
                        ? getString(R.string.count_one)
                        : getString(R.string.count_many, count);
                addYearHeader(inflater, String.valueOf(currentYear), countText, false);
            }
            addTimelineEntry(inflater, memory);
        }

        // Les souvenirs sans date gardent leur place, à la fin.
        if (!undated.isEmpty()) {
            addYearHeader(inflater, getString(R.string.timeline_unknown_title),
                    getString(R.string.timeline_unknown_phrase), true);
            for (Memory memory : undated) {
                addTimelineEntry(inflater, memory);
            }
        }
    }

    private int countMemoriesOfYear(List<Memory> memories, int year) {
        int count = 0;
        for (Memory memory : memories) {
            if (memory.getYear() == year) {
                count++;
            }
        }
        return count;
    }

    private void addYearHeader(LayoutInflater inflater, String title, String subtitle, boolean small) {
        View header = inflater.inflate(R.layout.item_timeline_year, container, false);
        TextView tvYear = header.findViewById(R.id.tvYear);
        TextView tvYearCount = header.findViewById(R.id.tvYearCount);
        tvYear.setText(title);
        if (small) {
            tvYear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        }
        tvYearCount.setText(subtitle);
        container.addView(header);
    }

    private void addTimelineEntry(LayoutInflater inflater, final Memory memory) {
        View entry = inflater.inflate(R.layout.item_timeline_entry, container, false);
        bindCard(entry, memory);

        // Point terracotta pour un souvenir qui compte
        View dot = entry.findViewById(R.id.timelineDot);
        dot.setBackgroundResource(memory.isImportant()
                ? R.drawable.bg_timeline_dot_important
                : R.drawable.bg_timeline_dot);

        entry.findViewById(R.id.cardContent).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMemory(memory.getId());
            }
        });
        container.addView(entry);
    }

    /** Remplit une carte de souvenir (layout item_memory_card). */
    private void bindCard(View card, Memory memory) {
        ImageView ivCover = card.findViewById(R.id.ivCover);
        TextView tvInitial = card.findViewById(R.id.tvCoverInitial);
        TextView tvTitle = card.findViewById(R.id.tvCardTitle);
        ImageView ivImportant = card.findViewById(R.id.ivCardImportant);
        TextView tvDate = card.findViewById(R.id.tvCardDate);
        TextView tvExcerpt = card.findViewById(R.id.tvCardExcerpt);
        TextView tvMeta = card.findViewById(R.id.tvCardMeta);

        tvTitle.setText(memory.getTitle());
        tvDate.setText(controller.formatDate(memory));
        ivImportant.setVisibility(memory.isImportant() ? View.VISIBLE : View.GONE);

        String description = memory.getDescription();
        if (description == null || description.isEmpty()) {
            tvExcerpt.setVisibility(View.GONE);
        } else {
            tvExcerpt.setVisibility(View.VISIBLE);
            tvExcerpt.setText(description);
        }
        tvMeta.setText(memory.getCategory());

        Bitmap cover = controller.loadThumbnail(memory.getCoverPhoto(), 250);
        if (cover != null) {
            ivCover.setImageBitmap(cover);
            ivCover.setVisibility(View.VISIBLE);
            tvInitial.setVisibility(View.GONE);
        } else {
            ivCover.setVisibility(View.GONE);
            tvInitial.setVisibility(View.VISIBLE);
            tvInitial.setText(memory.getTitle().substring(0, 1).toUpperCase(Locale.FRENCH));
        }
    }

    // =====================================================================
    // Mode « Les souvenirs qui comptent »
    // =====================================================================

    private void showCoreMemories() {
        container.removeAllViews();
        List<Memory> memories = controller.getImportant();
        tvEmpty.setVisibility(memories.isEmpty() ? View.VISIBLE : View.GONE);

        // 2 colonnes sur téléphone, 3 sur tablette (res/values-sw600dp/integers.xml)
        int columns = getResources().getInteger(R.integer.core_columns);
        int margin = getResources().getDimensionPixelSize(R.dimen.polaroid_grid_margin);
        LayoutInflater inflater = LayoutInflater.from(this);

        LinearLayout row = null;
        for (int i = 0; i < memories.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                container.addView(row);
            }

            final Memory memory = memories.get(i);
            View polaroid = inflater.inflate(R.layout.item_memory_polaroid, row, false);
            bindPolaroid(polaroid, memory);
            polaroid.setRotation(i % 2 == 0 ? -2f : 1.5f);
            polaroid.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openMemory(memory.getId());
                }
            });

            // Chaque Polaroïd prend la même part de la largeur (poids 1).
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            params.setMargins(margin, margin, margin, margin);
            row.addView(polaroid, params);
        }

        // Dernière ligne incomplète : des cases vides gardent la même largeur aux Polaroïds.
        int remaining = memories.size() % columns;
        if (row != null && remaining != 0) {
            for (int k = remaining; k < columns; k++) {
                View emptyCell = new View(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, 0, 1f);
                params.setMargins(margin, margin, margin, margin);
                row.addView(emptyCell, params);
            }
        }
    }

    /** Remplit un Polaroïd (layout item_memory_polaroid). */
    private void bindPolaroid(View polaroid, Memory memory) {
        ImageView ivPhoto = polaroid.findViewById(R.id.ivPolaroidPhoto);
        TextView tvInitial = polaroid.findViewById(R.id.tvPolaroidInitial);
        TextView tvTitle = polaroid.findViewById(R.id.tvPolaroidTitle);
        TextView tvDate = polaroid.findViewById(R.id.tvPolaroidDate);
        ImageView ivImportant = polaroid.findViewById(R.id.ivPolaroidImportant);

        tvTitle.setText(memory.getTitle());
        tvDate.setText(controller.formatDate(memory));
        // Ici tous les souvenirs comptent : le cœur sur chaque photo serait répétitif.
        ivImportant.setVisibility(View.GONE);

        Bitmap photo = controller.loadThumbnail(memory.getCoverPhoto(), 450);
        if (photo != null) {
            ivPhoto.setImageBitmap(photo);
            ivPhoto.setVisibility(View.VISIBLE);
            tvInitial.setVisibility(View.GONE);
        } else {
            ivPhoto.setVisibility(View.GONE);
            tvInitial.setVisibility(View.VISIBLE);
            tvInitial.setText(memory.getTitle().substring(0, 1).toUpperCase(Locale.FRENCH));
        }
    }
}
