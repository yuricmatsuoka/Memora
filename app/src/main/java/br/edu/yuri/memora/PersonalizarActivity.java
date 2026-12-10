package br.edu.yuri.memora;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import br.edu.yuri.memora.util.Temas;

// Tela para escolher o tema de cores dos botões. A escolha fica no SharedPreferences
// e é lida pela tela inicial (logo) e pela partida (botões).
public class PersonalizarActivity extends AppCompatActivity {

    private static final String TAG = "PersonalizarActivity";

    private ImageView imagePrevia;
    private TextView textDescricaoTema;
    private RadioGroup radioGroupTema;
    private Button buttonPronto;

    private SharedPreferences preferencias;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personalizar);
        Log.d(TAG, "onCreate");

        imagePrevia = findViewById(R.id.imagePrevia);
        textDescricaoTema = findViewById(R.id.textDescricaoTema);
        radioGroupTema = findViewById(R.id.radioGroupTema);
        buttonPronto = findViewById(R.id.buttonPronto);

        preferencias = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);

        // Marca o tema que já estava salvo (na primeira vez: Neon)
        int temaSalvo = preferencias.getInt(MainActivity.CHAVE_TEMA, Temas.TEMA_NEON);
        radioGroupTema.check(radioDoTema(temaSalvo));
        mostrarPrevia();

        // Ao trocar a opção, a prévia muda na hora (ainda sem salvar)
        radioGroupTema.setOnCheckedChangeListener((grupo, idMarcado) -> mostrarPrevia());
        buttonPronto.setOnClickListener(view -> salvarTema());
    }

    private void mostrarPrevia() {
        int tema = temaSelecionado();
        imagePrevia.setImageResource(Temas.logo(tema));

        if (tema == Temas.TEMA_PASTEL) {
            textDescricaoTema.setText(R.string.descricao_tema_pastel);
        } else if (tema == Temas.TEMA_ACESSIVEL) {
            textDescricaoTema.setText(R.string.descricao_tema_acessivel);
        } else {
            textDescricaoTema.setText(R.string.descricao_tema_neon);
        }
    }

    // Só grava ao tocar em "Pronto". Se o jogador voltar sem tocar, nada muda.
    private void salvarTema() {
        preferencias.edit()
                .putInt(MainActivity.CHAVE_TEMA, temaSelecionado())
                .apply();
        Toast.makeText(this, R.string.tema_salvo, Toast.LENGTH_SHORT).show();
        finish();
    }

    private int temaSelecionado() {
        int idMarcado = radioGroupTema.getCheckedRadioButtonId();
        if (idMarcado == R.id.radioPastel) {
            return Temas.TEMA_PASTEL;
        } else if (idMarcado == R.id.radioAcessivel) {
            return Temas.TEMA_ACESSIVEL;
        } else {
            return Temas.TEMA_NEON;
        }
    }

    private int radioDoTema(int tema) {
        if (tema == Temas.TEMA_PASTEL) {
            return R.id.radioPastel;
        } else if (tema == Temas.TEMA_ACESSIVEL) {
            return R.id.radioAcessivel;
        } else {
            return R.id.radioNeon;
        }
    }
}
