package br.com.igor.conferenciaqid;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int VINHO = Color.rgb(105, 8, 31);
    private static final int VINHO_ESCURO = Color.rgb(72, 5, 22);
    private static final int DOURADO = Color.rgb(211, 164, 77);
    private static final int CREME = Color.rgb(250, 246, 237);
    private static final int TEXTO = Color.rgb(52, 43, 42);
    private final String[] setores = {"Mercearia","Bebidas","Hipel","Bazar","Carnes","Horti Fruti","Padaria","Congelados","Iogurte","Pescados","Aves","Outro Perecí","Lanchonete","Insumo","Furto"};
    private final EditText[] campos = new EditText[15];
    private EditText informado;
    private TextView totalView, diferencaView, statusView, dataView;
    private final Locale pt = new Locale("pt","BR");
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(new Locale("pt","BR"));
    private android.content.SharedPreferences prefs;
    private boolean restaurando = false;\n    private boolean formatando = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("qid_b006", MODE_PRIVATE);
        montarTela();
        carregarDia();
        atualizar();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private GradientDrawable fundo(int cor, int raio, int borda, int corBorda) {
        GradientDrawable d = new GradientDrawable(); d.setColor(cor); d.setCornerRadius(dp(raio));
        if (borda > 0) d.setStroke(dp(borda), corBorda); return d;
    }
    private TextView texto(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private LinearLayout vertical() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private void montarTela() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(CREME);
        LinearLayout root=vertical(); root.setPadding(dp(18),dp(18),dp(18),dp(28)); scroll.addView(root);

        LinearLayout header=vertical(); header.setPadding(dp(18),dp(18),dp(18),dp(18));
        header.setBackground(fundo(VINHO,22,0,0));
        LinearLayout topo=new LinearLayout(this); topo.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this); logo.setImageResource(R.drawable.qid_user_logo); logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        topo.addView(logo,new LinearLayout.LayoutParams(dp(76),dp(76)));
        LinearLayout titulos=vertical(); titulos.setPadding(dp(14),0,0,0);
        TextView titulo=texto("QID diário",25,Color.WHITE); titulo.setTypeface(Typeface.DEFAULT,Typeface.BOLD); titulos.addView(titulo);
        TextView loja=texto("Filipe Matos  •  LOJA B006",11,Color.rgb(245,220,174)); loja.setTypeface(Typeface.DEFAULT,Typeface.BOLD); loja.setPadding(0,dp(5),0,0); titulos.addView(loja);
        topo.addView(titulos,new LinearLayout.LayoutParams(0,-2,1)); header.addView(topo);
        dataView=texto("",13,Color.rgb(255,239,215)); dataView.setPadding(0,dp(14),0,0); header.addView(dataView);
        root.addView(header);

        TextView sec=texto("Valores por setor",19,TEXTO); sec.setTypeface(null,Typeface.BOLD); sec.setPadding(dp(2),dp(22),0,dp(10)); root.addView(sec);
        LinearLayout lista=vertical(); lista.setPadding(dp(14),dp(4),dp(14),dp(4)); lista.setBackground(fundo(Color.WHITE,18,1,Color.rgb(235,226,211)));
        for(int i=0;i<setores.length;i++) {
            LinearLayout linha=new LinearLayout(this); linha.setGravity(Gravity.CENTER_VERTICAL); linha.setPadding(0,dp(3),0,dp(3));
            TextView nome=texto(setores[i],15,TEXTO); linha.addView(nome,new LinearLayout.LayoutParams(0,dp(50),1));
            EditText campo=new EditText(this); campo.setSingleLine(true); campo.setTextSize(15); campo.setHint("R$ 0,00");
            campo.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            campo.setPadding(dp(12),0,dp(12),0); campo.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
            campo.setTextColor(VINHO_ESCURO); campo.setHintTextColor(Color.rgb(168,157,147));
            campo.setBackground(fundo(CREME,11,1,Color.rgb(229,218,200)));
            linha.addView(campo,new LinearLayout.LayoutParams(dp(142),dp(44))); campos[i]=campo;
            lista.addView(linha);
            if(i<setores.length-1){View div=new View(this);div.setBackgroundColor(Color.rgb(241,236,228));lista.addView(div,new LinearLayout.LayoutParams(-1,dp(1)));}
            campo.addTextChangedListener(watcherMonetario(campo,()->{if(!restaurando){salvarDia();atualizar();}}));
        }
        root.addView(lista);

        LinearLayout resumo=vertical(); resumo.setPadding(dp(18),dp(16),dp(18),dp(16)); resumo.setBackground(fundo(Color.WHITE,18,1,Color.rgb(235,226,211)));
        TextView lbl=texto("QID TOTAL CALCULADO",11,Color.rgb(132,111,93)); lbl.setTypeface(null,Typeface.BOLD); resumo.addView(lbl);
        totalView=texto("R$ 0,00",30,VINHO); totalView.setTypeface(null,Typeface.BOLD); totalView.setPadding(0,dp(4),0,dp(10)); resumo.addView(totalView);
        TextView infol=texto("Total informado",14,TEXTO); infol.setTypeface(null,Typeface.BOLD); resumo.addView(infol);
        informado=new EditText(this); informado.setSingleLine(true); informado.setTextSize(17); informado.setHint("Digite o total informado");
        informado.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL); informado.setPadding(dp(12),0,dp(12),0);
        informado.setBackground(fundo(CREME,11,1,Color.rgb(229,218,200))); informado.setTextColor(VINHO_ESCURO);
        resumo.addView(informado,new LinearLayout.LayoutParams(-1,dp(50)));
        diferencaView=texto("Diferença: —",14,TEXTO); diferencaView.setPadding(0,dp(12),0,dp(4)); resumo.addView(diferencaView);
        statusView=texto("Informe o total para concluir a conferência.",13,Color.rgb(120,105,91)); resumo.addView(statusView);
        informado.addTextChangedListener(watcherMonetario(informado,()->{if(!restaurando){salvarDia();atualizar();}}));
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,dp(16),0,0);root.addView(resumo,rp);

        Button copiar=botao("Copiar mensagem para WhatsApp",VINHO,Color.WHITE); copiar.setOnClickListener(v->copiarMensagem());
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(54));bp.setMargins(0,dp(16),0,dp(8));root.addView(copiar,bp);
        Button historico=botao("Histórico e resumo mensal",Color.rgb(244,235,219),VINHO);historico.setOnClickListener(v->mostrarHistorico());root.addView(historico,new LinearLayout.LayoutParams(-1,dp(50)));
        Button limpar=botao("Limpar valores de hoje",Color.TRANSPARENT,Color.rgb(125,99,83));limpar.setOnClickListener(v->confirmarLimpeza());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.setMargins(0,dp(5),0,0);root.addView(limpar,lp);
        setContentView(scroll);
    }
    private Button botao(String s,int bg,int fg){Button b=new Button(this);b.setText(s);b.setTextColor(fg);b.setTextSize(14);b.setAllCaps(false);b.setTypeface(null,Typeface.BOLD);b.setBackground(fundo(bg,14, bg==Color.TRANSPARENT?1:0,Color.rgb(220,207,186)));return b;}
    private TextWatcher watcher(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){r.run();}public void afterTextChanged(Editable e){}};}
    // Máscara monetária: ao digitar números, aplica separador de milhar e duas casas decimais.
    // Ex.: 10000 -> 100,00; 100000 -> 1.000,00; 1000000 -> 10.000,00.
    private TextWatcher moneyWatcher(Runnable r) {
        return new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) {
                if (formatando) return;
                String digits = s.toString().replaceAll("[^0-9]", "");
                if (digits.isEmpty()) { r.run(); return; }
                try {
                    long cents = Long.parseLong(digits);
                    String formatted = moeda.format(cents / 100.0);
                    if (!formatted.equals(s.toString())) {
                        formatando = true;
                        EditText edit = (EditText) getCurrentFocus();
                        if (edit != null) {
                            edit.setText(formatted);
                            edit.setSelection(formatted.length());
                        }
                        formatando = false;
                    }
                } catch (Exception ignored) { formatando = false; }
                r.run();
            }
            public void afterTextChanged(Editable e) {}
        };
    }
    private void aplicarMascaraMoeda(EditText campo) {
        final boolean[] formatando = {false};
        campo.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) {}
            @Override public void afterTextChanged(Editable editable) {
                if (formatando[0]) return;
                String digitos = editable.toString().replaceAll("[^0-9]", "");
                if (digitos.isEmpty()) return;
                try {
                    long valor = Long.parseLong(digitos);
                    java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(pt);
                    nf.setGroupingUsed(true);
                    nf.setMinimumFractionDigits(2);
                    nf.setMaximumFractionDigits(2);
                    String formatado = nf.format(valor / 100.0);
                    formatando[0] = true;
                    campo.setText(formatado);
                    campo.setSelection(formatado.length());
                    formatando[0] = false;
                } catch (Exception ignored) { formatando[0] = false; }
            }
        });
    }
    private TextWatcher watcherMonetario(EditText campo, Runnable aoAlterar) {
        return new TextWatcher() {
            private boolean formatando = false;
            public void beforeTextChanged(CharSequence s,int st,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(Editable e) {
                if (formatando) return;
                String digitos = e.toString().replaceAll("[^0-9]", "");
                if (digitos.isEmpty()) {
                    aoAlterar.run();
                    return;
                }
                try {
                    long cent = Long.parseLong(digitos);
                    NumberFormat nf = NumberFormat.getNumberInstance(pt);
                    nf.setMinimumFractionDigits(2);
                    nf.setMaximumFractionDigits(2);
                    nf.setGroupingUsed(true);
                    String formatado = nf.format(cent / 100.0);
                    if (!formatado.equals(e.toString())) {
                        formatando = true;
                        campo.setText(formatado);
                        campo.setSelection(formatado.length());
                        formatando = false;
                    }
                } catch (NumberFormatException ignored) {}
                aoAlterar.run();
            }
        };
    }
    private String hoje(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    private String dataBr(){return new SimpleDateFormat("dd/MM/yy",pt).format(new Date());}
    private long centavos(EditText e){
        String s=e.getText().toString().trim().replace("R$","").replace(" ","").replace("\u00a0","");
        if(s.isEmpty())return 0; s=s.replace(".","").replace(",",".");
        try{return Math.round(Double.parseDouble(s)*100.0);}catch(Exception ex){return 0;}
    }
    private long soma(){long n=0;for(EditText e:campos)n+=centavos(e);return n;}
    private String br(long c){return moeda.format(c/100.0).replace("\u00a0","\u00a0");}
    private void atualizar(){
        long total=soma(),inf=centavos(informado);totalView.setText(br(total));
        boolean tem=!informado.getText().toString().trim().isEmpty();long dif=inf-total;
        if(!tem){diferencaView.setText("Diferença: —");statusView.setText("Informe o total para concluir a conferência.");statusView.setTextColor(Color.rgb(120,105,91));}
        else if(dif==0){diferencaView.setText("Diferença: R$ 0,00");statusView.setText("✓ CONFERÊNCIA CORRETA");statusView.setTextColor(Color.rgb(28,132,79));}
        else{diferencaView.setText("Diferença: "+br(Math.abs(dif))+(dif>0?" a mais":" a menos"));statusView.setText("✕ OS VALORES NÃO CONFEREM");statusView.setTextColor(Color.rgb(184,54,48));}
    }
    private JSONObject registro()throws Exception{JSONObject o=new JSONObject();o.put("date",dataBr());o.put("total",soma());o.put("informed",centavos(informado));for(int i=0;i<15;i++)o.put("s"+i,campos[i].getText().toString());return o;}
    private void salvarDia(){try{JSONObject all=new JSONObject(prefs.getString("history","{}"));all.put(hoje(),registro());prefs.edit().putString("history",all.toString()).apply();}catch(Exception ignored){}}
    private void carregarDia(){
        restaurando=true;dataView.setText("🗓️  "+dataBr()+"     •     Loja B006");
        try{JSONObject all=new JSONObject(prefs.getString("history","{}"));JSONObject o=all.optJSONObject(hoje());if(o!=null){for(int i=0;i<15;i++)campos[i].setText(o.optString("s"+i,""));if(o.has("informed")&&o.optLong("informed")>0)informado.setText(String.format(pt,"%.2f",o.optLong("informed")/100.0));}}catch(Exception ignored){}
        restaurando=false;
    }
    private String mensagem(){
        StringBuilder b=new StringBuilder();
        b.append("*🗓️Data: ").append(dataBr()).append("*\n");
        b.append("*▶️Loja: B006*\n\n");
        b.append("⚠️ *QID (Quebra identificada)*\n");
        for(int i=0;i<15;i++)b.append("☑️ *").append(setores[i]).append(": ").append(br(centavos(campos[i]))).append("*\n");
        b.append("\n▶️ *Qid Total: ").append(br(soma())).append("*");
        return b.toString();
    }
    private void copiarMensagem(){
        if(informado.getText().toString().trim().isEmpty()||centavos(informado)!=soma()){atualizar();new AlertDialog.Builder(this).setMessage("A mensagem só pode ser copiada quando o total informado for igual ao QID calculado.").setPositiveButton("OK",null).show();return;}
        ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("QID diário",mensagem()));
        new AlertDialog.Builder(this).setTitle("Conferência correta").setMessage("Mensagem copiada com a formatação para WhatsApp.").setPositiveButton("OK",null).show();
    }
    private void mostrarHistorico(){
        try{JSONObject all=new JSONObject(prefs.getString("history","{}"));String mes=new SimpleDateFormat("yyyy-MM",Locale.US).format(new Date());StringBuilder b=new StringBuilder("RESUMO DO MÊS\n\n");long total=0;int dias=0;
            java.util.Iterator<String> it=all.keys();while(it.hasNext()){String k=it.next();if(k.startsWith(mes)){JSONObject o=all.getJSONObject(k);long t=o.optLong("total");total+=t;dias++;b.append(o.optString("date",k)).append("  •  ").append(br(t)).append(o.optLong("total")==o.optLong("informed")?"  ✓":"  ✕").append("\n");}}
            b.append("\nDias registrados: ").append(dias).append("\nSoma dos totais: ").append(br(total));new AlertDialog.Builder(this).setTitle("Histórico B006").setMessage(b.toString()).setPositiveButton("Fechar",null).show();
        }catch(Exception e){new AlertDialog.Builder(this).setMessage("Nenhum registro encontrado.").setPositiveButton("OK",null).show();}
    }
    private void confirmarLimpeza(){new AlertDialog.Builder(this).setTitle("Limpar conferência?").setMessage("Os campos de hoje serão apagados.").setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(d,w)->{restaurando=true;for(EditText e:campos)e.setText("");informado.setText("");restaurando=false;salvarDia();atualizar();}).show();}
}
