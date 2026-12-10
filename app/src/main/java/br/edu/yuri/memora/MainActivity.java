package br.edu.yuri.memora;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import br.edu.yuri.memora.util.Temas;

public class MainActivity extends AppCompatActivity {

    // Nome do arquivo e chaves do SharedPreferences (a JogoActivity também vai usar)
    public static final String PREFS = "memora_prefs";
    public static final String CHAVE_APELIDO = "apelido";
    public static final String CHAVE_RECORDE = "recorde";
    public static final String CHAVE_NIVEL = "nivel";
    public static final String CHAVE_TEMA = "tema";

    private static final String TAG = "MainActivity";
    private static final int TAMANHO_MINIMO_APELIDO = 3;

    private ImageView imageLogo;
    private EditText editApelido;
    private TextView textRecorde;
    private TextView textDescricaoNivel;
    private RadioGroup radioGroupNivel;
    private Button buttonNovoJogo;
    private Button buttonHistorico;
    private Button buttonPersonalizar;

    private SharedPreferences preferencias;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Log.d(TAG, "onCreate");

        imageLogo = findViewById(R.id.imageLogo);
        editApelido = findViewById(R.id.editApelido);
        textRecorde = findViewById(R.id.textRecorde);
        textDescricaoNivel = findViewById(R.id.textDescricaoNivel);
        radioGroupNivel = findViewById(R.id.radioGroupNivel);
        buttonNovoJogo = findViewById(R.id.buttonNovoJogo);
        buttonHistorico = findViewById(R.id.buttonHistorico);
        buttonPersonalizar = findViewById(R.id.buttonPersonalizar);

        preferencias = getSharedPreferences(PREFS, MODE_PRIVATE);

        // Carrega o último apelido e o último nível usados (na primeira vez: vazio e Normal)
        editApelido.setText(preferencias.getString(CHAVE_APELIDO, ""));
        int nivelSalvo = preferencias.getInt(CHAVE_NIVEL, JogoActivity.NIVEL_NORMAL);
        radioGroupNivel.check(radioDoNivel(nivelSalvo));
        atualizarDescricaoNivel();

        radioGroupNivel.setOnCheckedChangeListener((grupo, idMarcado) -> atualizarDescricaoNivel());
        buttonNovoJogo.setOnClickListener(view -> iniciarJogo());
        buttonHistorico.setOnClickListener(view -> abrirHistorico());
        buttonPersonalizar.setOnClickListener(view ->
                startActivity(new Intent(this, PersonalizarActivity.class)));
    }

    // O recorde e o tema são lidos aqui e não no onCreate: quando o jogador volta da partida
    // ou da tela Personalizar, a MainActivity não é criada de novo, só volta para a frente.
    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");

        int recorde = preferencias.getInt(CHAVE_RECORDE, 0);
        textRecorde.setText(String.valueOf(recorde));

        int tema = preferencias.getInt(CHAVE_TEMA, Temas.TEMA_NEON);
        imageLogo.setImageResource(Temas.logo(tema));
    }

    private void iniciarJogo() {
        String apelido = editApelido.getText().toString().trim();

        if (apelido.isEmpty()) {
            editApelido.setError(getString(R.string.erro_apelido_vazio));
            editApelido.requestFocus();
            return;
        }
        if (apelido.length() < TAMANHO_MINIMO_APELIDO) {
            editApelido.setError(getString(R.string.erro_apelido_curto));
            editApelido.requestFocus();
            return;
        }

        int nivel = nivelSelecionado();

        // Guarda apelido e nível para já aparecerem escolhidos na próxima vez
        preferencias.edit()
                .putString(CHAVE_APELIDO, apelido)
                .putInt(CHAVE_NIVEL, nivel)
                .apply();

        Intent intent = new Intent(this, JogoActivity.class);
        intent.putExtra(JogoActivity.EXTRA_APELIDO, apelido);
        intent.putExtra(JogoActivity.EXTRA_NIVEL, nivel);
        startActivity(intent);
    }

    private int nivelSelecionado() {
        int idMarcado = radioGroupNivel.getCheckedRadioButtonId();
        if (idMarcado == R.id.radioFacil) {
            return JogoActivity.NIVEL_FACIL;
        } else if (idMarcado == R.id.radioDificil) {
            return JogoActivity.NIVEL_DIFICIL;
        } else {
            return JogoActivity.NIVEL_NORMAL;
        }
    }

    private int radioDoNivel(int nivel) {
        if (nivel == JogoActivity.NIVEL_FACIL) {
            return R.id.radioFacil;
        } else if (nivel == JogoActivity.NIVEL_DIFICIL) {
            return R.id.radioDificil;
        } else {
            return R.id.radioNormal;
        }
    }

    // Texto curto embaixo dos botões explicando o que o nível muda
    private void atualizarDescricaoNivel() {
        int nivel = nivelSelecionado();
        if (nivel == JogoActivity.NIVEL_FACIL) {
            textDescricaoNivel.setText(R.string.descricao_facil);
        } else if (nivel == JogoActivity.NIVEL_DIFICIL) {
            textDescricaoNivel.setText(R.string.descricao_dificil);
        } else {
            textDescricaoNivel.setText(R.string.descricao_normal);
        }
    }

    private void abrirHistorico() {
        Intent intent = new Intent(this, HistoricoActivity.class);
        startActivity(intent);
    }
}
