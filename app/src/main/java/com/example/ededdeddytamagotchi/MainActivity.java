package com.example.ededdeddytamagotchi;

import android.animation.ObjectAnimator;
import android.content.SharedPreferences;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private ImageView imgCharacter;
    private TextView txtCoins, txtMoodBubble;
    private ProgressBar barHunger, barFun, barEnergy;
    private Button btnSwitchEd, btnFeed, btnPlay, btnClean;

    // Estadísticas del Tamagotchi (0 a 100)
    private int hunger = 80;
    private int fun = 70;
    private int energy = 90;
    private int quarters = 3;

    // Índice de personaje: 0 = Eddy, 1 = Doble D, 2 = Ed
    private int currentEd = 0;
    private final String[] edNames = {"EDDY", "DOBLE D", "ED"};

    // Recursos gráficos ordenados por personaje [0 = Eddy, 1 = Doble D, 2 = Ed]
    private final int[] idleAnims = {
            R.drawable.anim_eddy_idle,
            R.drawable.anim_edd_idle,
            R.drawable.anim_ed_idle
    };
    private final int[] eatSprites = {
            R.drawable.eddy_eat,
            R.drawable.edd_eat,
            R.drawable.ed_eat
    };
    private final int[] actionSprites = {
            R.drawable.eddy_action,
            R.drawable.edd_action,
            R.drawable.ed_action
    };
    private final int[] sadSprites = {
            R.drawable.eddy_sad,
            R.drawable.edd_sad,
            R.drawable.ed_sad
    };

    private boolean isPerformingAction = false;
    private int currentDisplayedRes = -1;

    private final Handler gameHandler = new Handler(Looper.getMainLooper());
    private static final int TICK_INTERVAL_MS = 4000;
    private static final int ACTION_DURATION_MS = 1500;

    private final Runnable gameLoop = new Runnable() {
        @Override
        public void run() {
            decreaseStatsOverTime();
            updateUI();
            gameHandler.postDelayed(this, TICK_INTERVAL_MS);
        }
    };

    // Regresa al personaje a su animación normal después de comer o hacer una acción
    private final Runnable resetPoseRunnable = new Runnable() {
        @Override
        public void run() {
            isPerformingAction = false;
            updateCharacterSprite();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imgCharacter = findViewById(R.id.imgCharacter);
        txtCoins = findViewById(R.id.txtCoins);
        txtMoodBubble = findViewById(R.id.txtMoodBubble);
        barHunger = findViewById(R.id.barHunger);
        barFun = findViewById(R.id.barFun);
        barEnergy = findViewById(R.id.barEnergy);
        btnSwitchEd = findViewById(R.id.btnSwitchEd);
        btnFeed = findViewById(R.id.btnFeed);
        btnPlay = findViewById(R.id.btnPlay);
        btnClean = findViewById(R.id.btnClean);

        setupButtons();
        updateCharacterSprite();
    }

    private void setupButtons() {
        btnSwitchEd.setOnClickListener(v -> {
            animateBounce(v);
            gameHandler.removeCallbacks(resetPoseRunnable);
            isPerformingAction = false;

            currentEd = (currentEd + 1) % 3;
            btnSwitchEd.setText(edNames[currentEd]);
            txtMoodBubble.setText("¡Hola! Soy " + edNames[currentEd]);
            updateUI();
        });

        btnFeed.setOnClickListener(v -> {
            animateBounce(v);
            if (quarters > 0) {
                quarters--;
                int bonus = (currentEd == 2) ? 35 : 25;
                hunger = Math.min(100, hunger + bonus);
                txtMoodBubble.setText("¡Mmmm, rompequijadas!");
                playTemporarySprite(eatSprites[currentEd]);
            } else {
                txtMoodBubble.setText("¡Sin monedas! Haz una estafa");
                playTemporarySprite(sadSprites[currentEd]);
            }
            updateUI();
        });

        btnPlay.setOnClickListener(v -> {
            animateBounce(v);
            if (energy >= 15) {
                energy -= 15;
                fun = Math.min(100, fun + 30);
                int earned = (currentEd == 0) ? 2 : 1;
                quarters += earned;
                txtMoodBubble.setText("¡Estafa exitosa! +" + earned + " moneda(s)");
                playTemporarySprite(actionSprites[currentEd]);
            } else {
                txtMoodBubble.setText("Muy cansado para estafar...");
                playTemporarySprite(sadSprites[currentEd]);
            }
            updateUI();
        });

        btnClean.setOnClickListener(v -> {
            animateBounce(v);
            int bonus = (currentEd == 1) ? 40 : 25;
            energy = Math.min(100, energy + bonus);
            txtMoodBubble.setText("¡Limpio y listo para el callejón!");
            playTemporarySprite(actionSprites[currentEd]);
            updateUI();
        });
    }

    // Muestra el sprite de acción (comer, celebrar/limpiar, triste) por 1.5 segundos
    private void playTemporarySprite(int spriteResId) {
        gameHandler.removeCallbacks(resetPoseRunnable);
        isPerformingAction = true;
        setCharacterResource(spriteResId);
        animateBounce(imgCharacter);
        gameHandler.postDelayed(resetPoseRunnable, ACTION_DURATION_MS);
    }

    // Decide si el personaje debe verse en reposo (animado) o triste según sus barras
    private void updateCharacterSprite() {
        if (isPerformingAction) return;

        if (hunger < 30 || fun < 30 || energy < 30) {
            setCharacterResource(sadSprites[currentEd]);
        } else {
            setCharacterResource(idleAnims[currentEd]);
        }
    }

    // Cambia el recurso solo si es distinto al actual y conserva los píxeles nítidos
    private void setCharacterResource(int resId) {
        if (currentDisplayedRes == resId) return;
        currentDisplayedRes = resId;

        imgCharacter.setImageResource(resId);
        Drawable drawable = imgCharacter.getDrawable();

        if (drawable instanceof AnimationDrawable) {
            AnimationDrawable anim = (AnimationDrawable) drawable;
            for (int i = 0; i < anim.getNumberOfFrames(); i++) {
                Drawable frame = anim.getFrame(i);
                if (frame instanceof BitmapDrawable) {
                    ((BitmapDrawable) frame).getPaint().setFilterBitmap(false);
                }
            }
            anim.start();
        } else if (drawable instanceof BitmapDrawable) {
            ((BitmapDrawable) drawable).getPaint().setFilterBitmap(false);
        }
    }

    private void decreaseStatsOverTime() {
        hunger = Math.max(0, hunger - 2);
        fun = Math.max(0, fun - 2);
        int energyLoss = (currentEd == 1) ? 3 : 1;
        energy = Math.max(0, energy - energyLoss);
    }

    private void updateUI() {
        barHunger.setProgress(hunger);
        barFun.setProgress(fun);
        barEnergy.setProgress(energy);
        txtCoins.setText("25¢ x " + quarters);

        if (!isPerformingAction) {
            if (hunger < 30) {
                txtMoodBubble.setText("¡Tengo hambre de rompequijadas!");
            } else if (fun < 30) {
                txtMoodBubble.setText("¡Qué aburrido está el callejón!");
            } else if (energy < 30) {
                txtMoodBubble.setText("Necesito un baño y descanso...");
            }
        }

        updateCharacterSprite();
    }

    private void animateBounce(View view) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 0.9f, 1.05f, 1.0f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 0.9f, 1.05f, 1.0f);
        scaleX.setDuration(200);
        scaleY.setDuration(200);
        scaleX.start();
        scaleY.start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences prefs = getSharedPreferences("EdTamagotchiSave", MODE_PRIVATE);
        hunger = prefs.getInt("hunger", 80);
        fun = prefs.getInt("fun", 70);
        energy = prefs.getInt("energy", 90);
        quarters = prefs.getInt("quarters", 3);
        currentEd = prefs.getInt("currentEd", 0);

        long lastSavedTime = prefs.getLong("lastSavedTime", System.currentTimeMillis());
        long elapsedMinutes = (System.currentTimeMillis() - lastSavedTime) / 60000;

        int decay = (int) (elapsedMinutes / 5);
        hunger = Math.max(0, hunger - decay);
        fun = Math.max(0, fun - decay);
        energy = Math.max(0, energy - decay);

        isPerformingAction = false;
        currentDisplayedRes = -1;
        btnSwitchEd.setText(edNames[currentEd]);
        updateUI();
        gameHandler.postDelayed(gameLoop, TICK_INTERVAL_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameHandler.removeCallbacks(gameLoop);
        gameHandler.removeCallbacks(resetPoseRunnable);

        SharedPreferences.Editor editor = getSharedPreferences("EdTamagotchiSave", MODE_PRIVATE).edit();
        editor.putInt("hunger", hunger);
        editor.putInt("fun", fun);
        editor.putInt("energy", energy);
        editor.putInt("quarters", quarters);
        editor.putInt("currentEd", currentEd);
        editor.putLong("lastSavedTime", System.currentTimeMillis());
        editor.apply();
    }
}