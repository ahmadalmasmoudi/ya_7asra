package com.example.ya7asra.view;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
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
import com.example.ya7asra.model.Memory;

import java.util.List;
import java.util.Locale;

/**
 * VIEW — Écran d'accueil : le carnet ouvert.
 * Navigation vers tous les écrans, phrase du jour, souvenirs récents en Polaroïds
 * et nom du propriétaire du carnet (SharedPreferences, cours chapitre 4).
 */
public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "ya7asra_prefs";
    private static final String KEY_OWNER = "owner_name";
    private static final int RECENT_COUNT = 5;

    private MemoryController controller;
    private SharedPreferences prefs;

    private TextView tvOwner;
    private TextView tvEmptyRecent;
    private View recentScroll;
    private LinearLayout recentContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        controller = new MemoryController(this);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        tvOwner = findViewById(R.id.tvOwner);
        tvEmptyRecent = findViewById(R.id.tvEmptyRecent);
        recentScroll = findViewById(R.id.recentScroll);
        recentContainer = findViewById(R.id.recentContainer);

        TextView tvDailyPhrase = findViewById(R.id.tvDailyPhrase);
        tvDailyPhrase.setText(controller.getPhraseOfTheDay());

        // Appui long sur la couverture : signer le carnet.
        findViewById(R.id.notebookCover).setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showOwnerDialog();
                return true;
            }
        });

        findViewById(R.id.btnWrite).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AddEditMemoryActivity.class));
            }
        });

        findViewById(R.id.tileTimeline).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTimeline(TimelineActivity.MODE_TIMELINE);
            }
        });

        findViewById(R.id.tileCore).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTimeline(TimelineActivity.MODE_CORE);
            }
        });

        findViewById(R.id.tileSearch).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });

        findViewById(R.id.tileLessons).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LessonsActivity.class));
            }
        });

        findViewById(R.id.tileRevisit).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                revisit();
            }
        });
    }

    /** Appelée à chaque retour sur l'accueil : les données ont peut-être changé. */
    @Override
    protected void onResume() {
        super.onResume();
        refreshOwner();
        refreshRecentMemories();
    }

    @Override
    protected void onDestroy() {
        controller.close();
        super.onDestroy();
    }

    // ----- Navigation -----

    private void openTimeline(String mode) {
        Intent intent = new Intent(this, TimelineActivity.class);
        intent.putExtra(TimelineActivity.EXTRA_MODE, mode);
        startActivity(intent);
    }

    private void openMemory(long memoryId) {
        Intent intent = new Intent(this, MemoryDetailActivity.class);
        intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, memoryId);
        startActivity(intent);
    }

    /** Rouvre un souvenir ancien choisi au hasard par le Controller. */
    private void revisit() {
        Memory memory = controller.pickMemoryToRevisit();
        if (memory == null) {
            boolean notebookEmpty = controller.getRecent(1).isEmpty();
            int message = notebookEmpty ? R.string.empty_memories : R.string.revisit_none;
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            return;
        }
        openMemory(memory.getId());
    }

    // ----- Nom du carnet (SharedPreferences) -----

    private void refreshOwner() {
        String owner = prefs.getString(KEY_OWNER, "");
        if (owner.isEmpty()) {
            tvOwner.setText(R.string.owner_unsigned);
        } else {
            tvOwner.setText(getString(R.string.owner_format, owner));
        }
    }

    private void showOwnerDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_owner_name, null);
        final EditText etOwnerName = dialogView.findViewById(R.id.etOwnerName);
        etOwnerName.setText(prefs.getString(KEY_OWNER, ""));

        new AlertDialog.Builder(this)
                .setTitle(R.string.owner_dialog_title)
                .setView(dialogView)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putString(KEY_OWNER, etOwnerName.getText().toString().trim());
                        editor.apply();
                        refreshOwner();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ----- Souvenirs récents -----

    private void refreshRecentMemories() {
        recentContainer.removeAllViews();
        List<Memory> recent = controller.getRecent(RECENT_COUNT);

        if (recent.isEmpty()) {
            recentScroll.setVisibility(View.GONE);
            tvEmptyRecent.setVisibility(View.VISIBLE);
            return;
        }
        recentScroll.setVisibility(View.VISIBLE);
        tvEmptyRecent.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < recent.size(); i++) {
            final Memory memory = recent.get(i);
            View polaroid = inflater.inflate(R.layout.item_memory_polaroid, recentContainer, false);
            bindPolaroid(polaroid, memory);
            // Inclinaison alternée, comme des photos posées sur une table.
            polaroid.setRotation(i % 2 == 0 ? -2f : 2f);
            polaroid.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openMemory(memory.getId());
                }
            });
            recentContainer.addView(polaroid);
        }
    }

    /** Remplit un Polaroïd avec les données d'un souvenir. */
    private void bindPolaroid(View polaroid, Memory memory) {
        ImageView ivPhoto = polaroid.findViewById(R.id.ivPolaroidPhoto);
        TextView tvInitial = polaroid.findViewById(R.id.tvPolaroidInitial);
        TextView tvTitle = polaroid.findViewById(R.id.tvPolaroidTitle);
        TextView tvDate = polaroid.findViewById(R.id.tvPolaroidDate);
        ImageView ivImportant = polaroid.findViewById(R.id.ivPolaroidImportant);

        tvTitle.setText(memory.getTitle());
        tvDate.setText(controller.formatDate(memory));
        ivImportant.setVisibility(memory.isImportant() ? View.VISIBLE : View.GONE);

        Bitmap photo = controller.loadThumbnail(memory.getCoverPhoto(), 400);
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
