package com.example.ya7asra.view;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ya7asra.R;
import com.example.ya7asra.controller.MemoryController;
import com.example.ya7asra.model.Memory;

import java.util.List;
import java.util.Locale;

/**
 * VIEW — Recherche par mot-clé (titre, texte, tags) et filtres
 * (catégorie, émotion, période, souvenirs qui comptent).
 * La liste se met à jour pendant la saisie et à chaque changement de filtre.
 */
public class SearchActivity extends AppCompatActivity {

    private MemoryController controller;

    private EditText etSearch;
    private Button btnToggleFilters;
    private LinearLayout filtersPanel;
    private Spinner spFilterCategory;
    private Spinner spFilterEmotion;
    private EditText etYearFrom;
    private EditText etYearTo;
    private CheckBox cbOnlyImportant;
    private TextView tvResultCount;
    private LinearLayout resultsContainer;
    private TextView tvNoResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        controller = new MemoryController(this);

        etSearch = findViewById(R.id.etSearch);
        btnToggleFilters = findViewById(R.id.btnToggleFilters);
        filtersPanel = findViewById(R.id.filtersPanel);
        spFilterCategory = findViewById(R.id.spFilterCategory);
        spFilterEmotion = findViewById(R.id.spFilterEmotion);
        etYearFrom = findViewById(R.id.etYearFrom);
        etYearTo = findViewById(R.id.etYearTo);
        cbOnlyImportant = findViewById(R.id.cbOnlyImportant);
        tvResultCount = findViewById(R.id.tvResultCount);
        resultsContainer = findViewById(R.id.resultsContainer);
        tvNoResult = findViewById(R.id.tvNoResult);

        // Un seul écouteur de texte pour le mot-clé et les deux années (addTextChangedListener)
        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                runSearch();
            }
        };
        etSearch.addTextChangedListener(textWatcher);
        etYearFrom.addTextChangedListener(textWatcher);
        etYearTo.addTextChangedListener(textWatcher);

        // Un seul écouteur de sélection pour les deux listes déroulantes (setOnItemSelectedListener)
        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                runSearch();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spFilterCategory.setOnItemSelectedListener(filterListener);
        spFilterEmotion.setOnItemSelectedListener(filterListener);

        cbOnlyImportant.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                runSearch();
            }
        });

        btnToggleFilters.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleFilters();
            }
        });

        findViewById(R.id.btnResetFilters).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                spFilterCategory.setSelection(0);
                spFilterEmotion.setSelection(0);
                etYearFrom.setText("");
                etYearTo.setText("");
                cbOnlyImportant.setChecked(false);
                runSearch();
            }
        });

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
        runSearch();   // un souvenir a peut-être été modifié ou supprimé entre-temps
    }

    @Override
    protected void onDestroy() {
        controller.close();
        super.onDestroy();
    }

    private void toggleFilters() {
        if (filtersPanel.getVisibility() == View.VISIBLE) {
            filtersPanel.setVisibility(View.GONE);
            btnToggleFilters.setText(R.string.btn_show_filters);
        } else {
            filtersPanel.setVisibility(View.VISIBLE);
            btnToggleFilters.setText(R.string.btn_hide_filters);
        }
    }

    /** Lit le mot-clé et les filtres, demande les résultats au Controller et les affiche. */
    private void runSearch() {
        String keyword = etSearch.getText().toString();

        // Position 0 = « Toutes les catégories » / « Toutes les émotions » : pas de filtre
        String category = null;
        if (spFilterCategory.getSelectedItemPosition() > 0) {
            category = spFilterCategory.getSelectedItem().toString();
        }
        String emotion = null;
        if (spFilterEmotion.getSelectedItemPosition() > 0) {
            emotion = spFilterEmotion.getSelectedItem().toString();
        }
        Integer yearFrom = readYear(etYearFrom);
        Integer yearTo = readYear(etYearTo);
        boolean onlyImportant = cbOnlyImportant.isChecked();

        List<Memory> results = controller.search(keyword, category, emotion,
                yearFrom, yearTo, onlyImportant);
        showResults(results, keyword.trim().isEmpty() && !hasActiveFilter());
    }

    private boolean hasActiveFilter() {
        return spFilterCategory.getSelectedItemPosition() > 0
                || spFilterEmotion.getSelectedItemPosition() > 0
                || readYear(etYearFrom) != null
                || readYear(etYearTo) != null
                || cbOnlyImportant.isChecked();
    }

    private void showResults(List<Memory> results, boolean nothingTyped) {
        resultsContainer.removeAllViews();

        if (results.isEmpty()) {
            tvResultCount.setVisibility(View.GONE);
            tvNoResult.setVisibility(View.VISIBLE);
            // Carnet vide : on affiche la phrase d'absence de souvenirs plutôt que « Rien ici ».
            tvNoResult.setText(nothingTyped ? R.string.empty_memories : R.string.search_no_result);
            return;
        }

        tvNoResult.setVisibility(View.GONE);
        tvResultCount.setVisibility(View.VISIBLE);
        if (results.size() == 1) {
            tvResultCount.setText(R.string.result_one);
        } else {
            tvResultCount.setText(getString(R.string.result_many, results.size()));
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (final Memory memory : results) {
            View card = inflater.inflate(R.layout.item_memory_card, resultsContainer, false);
            bindCard(card, memory);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(SearchActivity.this, MemoryDetailActivity.class);
                    intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, memory.getId());
                    startActivity(intent);
                }
            });
            resultsContainer.addView(card);
        }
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

        // Catégorie et émotion, pour voir pourquoi le souvenir correspond aux filtres
        String meta = memory.getCategory();
        if (memory.getEmotion() != null && !memory.getEmotion().isEmpty()) {
            meta = meta + "  ·  " + memory.getEmotion();
        }
        tvMeta.setText(meta);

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

    /** Lit une année (4 chiffres) ou renvoie null si le champ est vide ou incomplet. */
    private Integer readYear(EditText field) {
        String text = field.getText().toString().trim();
        if (text.length() != 4) {
            return null;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
