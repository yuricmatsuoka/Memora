package br.edu.yuri.memora.util;

import br.edu.yuri.memora.R;

// Os temas de cores dos 4 botões. Fica numa classe separada porque três telas usam:
// a tela inicial (logo), a Personalizar (prévia) e a partida (botões).
public final class Temas {

    public static final int TEMA_NEON = 0;
    public static final int TEMA_PASTEL = 1;
    public static final int TEMA_ACESSIVEL = 2;

    private Temas() { }

    // Cores na ordem dos botões: cima-esquerda, cima-direita, baixo-esquerda, baixo-direita
    public static int[] cores(int tema) {
        if (tema == TEMA_PASTEL) {
            return new int[] {R.color.pastel_menta, R.color.pastel_coral,
                    R.color.pastel_baunilha, R.color.pastel_lavanda};
        } else if (tema == TEMA_ACESSIVEL) {
            return new int[] {R.color.acessivel_laranja, R.color.acessivel_azul,
                    R.color.acessivel_amarelo, R.color.acessivel_rosa};
        } else {
            return new int[] {R.color.verde_aceso, R.color.vermelho_aceso,
                    R.color.amarelo_aceso, R.color.azul_aceso};
        }
    }

    // Logo com as cores do tema
    public static int logo(int tema) {
        if (tema == TEMA_PASTEL) {
            return R.drawable.img_logo_pastel;
        } else if (tema == TEMA_ACESSIVEL) {
            return R.drawable.img_logo_acessivel;
        } else {
            return R.drawable.img_logo;
        }
    }
}
