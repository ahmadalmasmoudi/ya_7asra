package com.example.ya7asra.view;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ya7asra.R;
import com.example.ya7asra.controller.MemoryController;
import com.example.ya7asra.model.Memory;

import java.util.ArrayList;
import java.util.List;

/**
 * VIEW — Formulaire pour ajouter un souvenir, ou le modifier si l'Intent contient son identifiant.
 */
public class AddEditMemoryActivity extends AppCompatActivity {

    private static final String STATE_PHOTOS = "state_photos";
    private static final String STATE_PENDING = "state_pending";

    private MemoryController controller;
    private Memory memory;                 // null = nouveau souvenir
    private boolean saved = false;

    // Photos affichées dans le formulaire (anciennes + nouvelles)
    private ArrayList<String> photoPaths = new ArrayList<>();
    // Photos copiées pendant cette saisie : effacées si l'utilisateur quitte sans enregistrer
    private ArrayList<String> pendingPaths = new ArrayList<>();

    private EditText etTitle;
    private EditText etDescription;
    private EditText etDay;
    private EditText etYear;
    private EditText etTags;
    private Spinner spMonth;
    private Spinner spCategory;
    private CheckBox cbUnknownDate;
    private CheckBox cbApproximate;
    private LinearLayout dateFields;
    private LinearLayout photoContainer;
    private TextView tvNoPhoto;
    private RadioGroup rgEmotion;
    private Switch swImportant;

    /*
     * Hors cours : ouvrir la galerie (Intent implicite) et récupérer les photos choisies.
     * GetMultipleContents permet d'en choisir plusieurs, sans demander de permission.
     */
    private final ActivityResultLauncher<String> photoPicker = registerForActivityResult(
            new ActivityResultContracts.GetMultipleContents(),
            new ActivityResultCallback<List<Uri>>() {
                @Override
                public void onActivityResult(List<Uri> uris) {
                    if (uris == null) {
                        return;
                    }
                    for (Uri uri : uris) {
                        String path = controller.copyPhotoToApp(uri);
                        if (path != null) {
                            photoPaths.add(path);
                            pendingPaths.add(path);
                        }
                    }
                    refreshPhotoStrip();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_memory);

        controller = new MemoryController(this);

        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etDay = findViewById(R.id.etDay);
        etYear = findViewById(R.id.etYear);
        etTags = findViewById(R.id.etTags);
        spMonth = findViewById(R.id.spMonth);
        spCategory = findViewById(R.id.spCategory);
        cbUnknownDate = findViewById(R.id.cbUnknownDate);
        cbApproximate = findViewById(R.id.cbApproximate);
        dateFields = findViewById(R.id.dateFields);
        photoContainer = findViewById(R.id.photoContainer);
        tvNoPhoto = findViewById(R.id.tvNoPhoto);
        rgEmotion = findViewById(R.id.rgEmotion);
        swImportant = findViewById(R.id.swImportant);

        // Mode modification si un identifiant est transmis par l'Intent
        long memoryId = getIntent().getLongExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, 0);
        if (memoryId != 0) {
            memory = controller.getMemory(memoryId);
        }
        if (memory != null) {
            TextView tvFormTitle = findViewById(R.id.tvFormTitle);
            tvFormTitle.setText(R.string.form_title_edit);
            fillForm(memory);
        }

        // Photos : après une rotation de l'écran, on reprend les listes sauvegardées
        if (savedInstanceState != null) {
            ArrayList<String> savedPhotos = savedInstanceState.getStringArrayList(STATE_PHOTOS);
            ArrayList<String> savedPending = savedInstanceState.getStringArrayList(STATE_PENDING);
            if (savedPhotos != null) {
                photoPaths = savedPhotos;
            }
            if (savedPending != null) {
                pendingPaths = savedPending;
            }
        } else if (memory != null) {
            photoPaths = new ArrayList<>(memory.getPhotoPaths());
        }
        refreshPhotoStrip();

        // Événements
        cbUnknownDate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                updateDateFields(isChecked);
            }
        });
        updateDateFields(cbUnknownDate.isChecked());

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnAddPhoto).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                photoPicker.launch("image/*");
            }
        });

        findViewById(R.id.btnSave).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_PHOTOS, photoPaths);
        outState.putStringArrayList(STATE_PENDING, pendingPaths);
    }

    @Override
    protected void onDestroy() {
        // L'utilisateur quitte sans enregistrer : les photos copiées pour rien sont effacées.
        if (isFinishing() && !saved) {
            for (String path : pendingPaths) {
                controller.discardPhoto(path);
            }
        }
        controller.close();
        super.onDestroy();
    }

    /** Remplit le formulaire avec un souvenir existant (mode modification). */
    private void fillForm(Memory m) {
        etTitle.setText(m.getTitle());
        etDescription.setText(m.getDescription());

        if (m.hasDate()) {
            cbUnknownDate.setChecked(false);
            etYear.setText(String.valueOf(m.getYear()));
            spMonth.setSelection(m.getMonth());
            if (m.getDay() > 0) {
                etDay.setText(String.valueOf(m.getDay()));
            }
            cbApproximate.setChecked(m.isApproximate());
        } else {
            cbUnknownDate.setChecked(true);
        }

        String[] categories = getResources().getStringArray(R.array.categories);
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equals(m.getCategory())) {
                spCategory.setSelection(i);
            }
        }

        for (int i = 0; i < rgEmotion.getChildCount(); i++) {
            RadioButton rb = (RadioButton) rgEmotion.getChildAt(i);
            if (rb.getText().toString().equals(m.getEmotion())) {
                rgEmotion.check(rb.getId());
            }
        }

        etTags.setText(m.getTags());
        swImportant.setChecked(m.isImportant());
    }

    /** Cache les champs de date quand « Je ne connais pas la date » est cochée. */
    private void updateDateFields(boolean dateUnknown) {
        int visibility = dateUnknown ? View.GONE : View.VISIBLE;
        dateFields.setVisibility(visibility);
        cbApproximate.setVisibility(visibility);
    }

    /** Affiche une miniature par photo, avec une croix pour la retirer. */
    private void refreshPhotoStrip() {
        photoContainer.removeAllViews();
        tvNoPhoto.setVisibility(photoPaths.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (final String path : photoPaths) {
            View thumb = inflater.inflate(R.layout.item_photo_thumb, photoContainer, false);
            ImageView ivThumb = thumb.findViewById(R.id.ivThumb);
            ivThumb.setImageBitmap(controller.loadThumbnail(path, 240));

            ImageButton btnRemove = thumb.findViewById(R.id.btnRemovePhoto);
            btnRemove.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    photoPaths.remove(path);
                    // Une photo ajoutée pendant cette saisie peut être effacée tout de suite.
                    // Une ancienne photo ne sera effacée qu'à l'enregistrement.
                    if (pendingPaths.remove(path)) {
                        controller.discardPhoto(path);
                    }
                    refreshPhotoStrip();
                }
            });
            photoContainer.addView(thumb);
        }
    }

    /** Lit le formulaire, demande au Controller de valider puis d'enregistrer. */
    private void save() {
        Memory m = (memory != null) ? memory : new Memory();

        m.setTitle(etTitle.getText().toString().trim());
        m.setDescription(etDescription.getText().toString().trim());

        if (cbUnknownDate.isChecked()) {
            m.setYear(null);
            m.setMonth(0);
            m.setDay(0);
            m.setApproximate(false);
        } else {
            m.setYear(readNumber(etYear));
            m.setMonth(spMonth.getSelectedItemPosition());   // position 0 = mois inconnu
            Integer day = readNumber(etDay);
            m.setDay(day == null ? 0 : day);
            m.setApproximate(cbApproximate.isChecked());
        }

        int checkedId = rgEmotion.getCheckedRadioButtonId();
        if (checkedId != -1) {
            RadioButton rb = findViewById(checkedId);
            m.setEmotion(rb.getText().toString());
        } else {
            m.setEmotion(null);
        }

        m.setCategory(spCategory.getSelectedItem().toString());
        m.setTags(etTags.getText().toString().trim());
        m.setImportant(swImportant.isChecked());
        m.setPhotoPaths(new ArrayList<>(photoPaths));

        String error = controller.validate(m);
        if (error != null) {
            Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            return;
        }

        long id = controller.saveMemory(m);
        if (id == -1) {
            Toast.makeText(this, R.string.error_save, Toast.LENGTH_LONG).show();
            return;
        }

        saved = true;
        Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    /** Lit un nombre dans un champ, ou renvoie null si le champ est vide. */
    private Integer readNumber(EditText field) {
        String text = field.getText().toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
