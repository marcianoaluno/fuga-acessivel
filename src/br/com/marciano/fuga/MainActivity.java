package br.com.marciano.fuga;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    TextToSpeech tts; boolean ttsOk=false;
    LinearLayout root; TextView titulo, info, cena;
    Handler handler=new Handler(); Random rnd=new Random();
    SoundPool pool; int idMotor=0,idSirene=0,idPistola=0,idExplosao=0,idOndas=0,idFeira=0,idChuva=0,streamMotor=0,streamSirene=0,streamSirene2=0,streamOndas=0,streamFeira=0,streamChuva=0; int tirosNaViatura=0; boolean poolPronto=false;
    String[] cidades={"Maceió","Recife","Salvador","Fortaleza","Belo Horizonte","Rio de Janeiro","São Paulo","Curitiba","Porto Alegre","Brasília"};
    String[] veiculos={"carro","moto","bicicleta","patins elétricos","corrida a pé"};
    int fase=1, veiculo=0, marcha=1, velocidade=0, distancia=0, meta=3000, policia=220, vida=100, balas=10, bombas=20, granadas=20, pontos=0, estrelas=1, viaturas=0, viaturasAtras=1;
    String[] pontosCidade={"pela padaria","pelo ponto de ônibus","pela farmácia","pelo posto de gasolina","pela escola","pelo mercado","pela praça","pela igreja","pela oficina","pela sorveteria","pelo banco","pela lanchonete","pelo hospital","pela estação","pelo shopping"};
    int proximoPonto=350, pontoIdx=0, transitoEm=1000, transitoTipo=0, transitoLado=1, proximaViaturaEm=1400; boolean transitoAvisado=false, retaLonga=false;
    int quebraEm=1200; boolean quebraAvisado=false, caido=false, pneuFurado=false;
    int bloqueioEm=2200; boolean bloqueioAvisado=false;
    int becoEm=900, becoLado=1; boolean becoAvisado=false; long policiaArrodeandoAte=0;
    int praiaEm=1700, praiaFim=0, naAreiaAte=0; boolean praiaAvisado=false, praiaAtiva=false;
    int feiraEm=2600, feiraLado=1, naFeiraAte=0; boolean feiraAvisado=false;
    long proximoPareAt=0, proximoTiroPoliciaAt=0, bracoFeridoAte=0, pernaFeridaAte=0;
    int eventoTipo=0, eventoEm=1800, eventoLado=1, eventoIdx=0; boolean eventoAvisado=false;
    int[] eventos={1,8,7,2,4,5,3,6};
    boolean helicopteroLigado=false; long proximoHeliAt=0, fumacaProntaAt=0, chuvaAte=0; int chuvaEm=2800; boolean chovendo=false;
    int curvaEm=-1, curvaLado=0; boolean jogando=false, pausado=false;
    long ultimoAviso=0, falaLivreAt=0;
    SharedPreferences prefs;

    public void onCreate(Bundle b){ super.onCreate(b); prefs=getSharedPreferences("fuga",MODE_PRIVATE);
        tts=new TextToSpeech(this,this);
        ScrollView sv=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,24,24,24); root.setBackgroundColor(Color.rgb(18,24,48)); sv.addView(root); setContentView(sv);
        menu();
    }
    public void onInit(int s){ if(s==TextToSpeech.SUCCESS){ tts.setLanguage(new Locale("pt","BR")); tts.setSpeechRate(1.45f); ttsOk=true; } }
    // Narração rápida em tempo real: fala nova substitui a velha, urgente tem prioridade e baixa só entra livre, sem perigo.
    void marcarFala(String t){ falaLivreAt=System.currentTimeMillis()+Math.min(4200,450+t.length()*34L); }
    void falar(String t){ if(info!=null) info.setText(t); if(!ttsOk) return;
        tts.setSpeechRate(1.45f); tts.speak(t,TextToSpeech.QUEUE_FLUSH,null,"fuga"); marcarFala(t); }
    void falarUrgente(String t){ if(info!=null) info.setText(t); if(ttsOk){ tts.setSpeechRate(1.5f); tts.speak(t,TextToSpeech.QUEUE_FLUSH,null,"urgente"); } marcarFala(t); }
    boolean perigoAtivo(){ return transitoAvisado||bloqueioAvisado||quebraAvisado||becoAvisado||praiaAvisado||feiraAvisado||eventoAvisado||(curvaEm>0&&distancia>=curvaEm-500&&distancia<curvaEm+80); }
    void falarFila(String t){ long agora=System.currentTimeMillis();
        if(perigoAtivo()||agora<falaLivreAt||(ttsOk&&tts.isSpeaking())) return;
        if(ttsOk) tts.speak(t,TextToSpeech.QUEUE_ADD,null,"baixa"+agora); marcarFala(t); }
    String nomePolicia(){ return veiculo==4?"policial a pé":veiculo==1?"polícia de moto":veiculo==0?"viatura":"polícia"; }
    String perseguidores(){ return veiculo==4?"Polícia a pé atrás, e outros de carro e moto por perto!":veiculo==1?"Polícia de moto atrás, com viatura junto!":veiculo==0?"Viatura atrás, com polícia de moto junto!":"Polícia atrás, misturada de carro e moto!"; }
    void som(int id){ try{ MediaPlayer mp=MediaPlayer.create(this,id); if(mp!=null){ mp.setOnCompletionListener(m->m.release()); mp.start(); } }catch(Exception e){} }
    void vibrar(long ms){ try{ Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE); if(v!=null) v.vibrate(ms);}catch(Exception e){} }
    TextView texto(String t,int tam,int cor){ TextView v=new TextView(this); v.setText(t); v.setTextSize(tam); v.setTextColor(cor); v.setGravity(Gravity.CENTER); v.setPadding(8,10,8,10); root.addView(v); return v; }
    Button botao(String t, View.OnClickListener l){ Button btn=new Button(this); btn.setText(t); btn.setContentDescription(t); btn.setTextSize(24); btn.setMinHeight(120); btn.setAllCaps(false);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,8,0,8); btn.setLayoutParams(p); btn.setOnClickListener(l); root.addView(btn); return btn; }
    void limpar(){ pararLoop(); root.removeAllViews(); }
    void pararLoop(){ handler.removeCallbacksAndMessages(null); }
    void pararSons(){ if(pool!=null){ try{pool.autoPause(); if(streamMotor!=0)pool.stop(streamMotor); if(streamSirene!=0)pool.stop(streamSirene); if(streamSirene2!=0)pool.stop(streamSirene2); if(streamOndas!=0)pool.stop(streamOndas); if(streamFeira!=0)pool.stop(streamFeira); if(streamChuva!=0)pool.stop(streamChuva); pool.release();}catch(Exception e){} pool=null; } streamMotor=streamSirene=streamSirene2=streamOndas=streamFeira=streamChuva=0; idMotor=idSirene=idPistola=idExplosao=idOndas=idFeira=idChuva=0; poolPronto=false; }
    void tocarLoops(){ if(pool==null||!poolPronto||!jogando) return;
        if(streamSirene==0 && idSirene!=0) streamSirene=pool.play(idSirene,0.4f,0.4f,2,-1,1.0f);
        if(viaturasAtras>=2 && streamSirene2==0 && idSirene!=0) streamSirene2=pool.play(idSirene,0.18f,0.28f,2,-1,1.09f);
        if(veiculo!=2 && streamMotor==0 && idMotor!=0) streamMotor=pool.play(idMotor,veiculo>=3?0.3f:0.55f,veiculo>=3?0.3f:0.55f,1,-1,veiculo==3?1.5f:0.9f);
    }

    void menu(){ jogando=false; pararSons(); limpar();
        titulo=texto("Fuga Acessível",40,Color.YELLOW);
        cena=texto("🚓  🏙️  🚗",44,Color.WHITE); cena.setContentDescription("Cidade com viatura e carro");
        info=texto("Fuja da polícia pelas cidades, só pelo som.",22,Color.WHITE);
        botao("Jogar",v->iniciar(prefs.getInt("fase",1)));
        botao("Fases",v->fases());
        botao("Como jogar",v->como());
        botao("Sobre o criador",v->sobre());
    }
    void fases(){ limpar(); titulo=texto("Fases",36,Color.YELLOW); info=texto("Escolha a cidade da fuga.",22,Color.WHITE);
        int liberada=prefs.getInt("liberada",1);
        for(int i=1;i<=10;i++){ final int f=i; String nome="Fase "+f+": "+cidades[f-1]+", de "+veiculos[(f-1)%5]+(f>liberada?", bloqueada":"");
            Button btn=botao(nome,v->{ if(f<=liberada) iniciar(f); else falar("Fase bloqueada. Vença a fase anterior."); }); }
        botao("Voltar",v->menu());
    }
    void como(){ limpar(); titulo=texto("Como jogar",36,Color.YELLOW);
        info=texto("Você é o fugitivo. A polícia vem atrás com a sirene. O acelerador é automático: o veículo acelera sozinho, sem segurar botão. Aperte Acelerar só se quiser mais velocidade. Quando ouvir curva para a esquerda ou para a direita, aperte o lado certo antes de chegar nela. A arma tem dez balas antes de recarregar: dois tiros destroem a viatura. A cidade é viva: você passa pela padaria, ponto de ônibus, farmácia e outros lugares. Cuidado com carros passando, carro e moto na contramão: ouça de que lado vêm e corte para o outro lado com Esquerda ou Direita. Cada vez mais viaturas entram atrás. Troque entre carro, moto, bicicleta, patins elétricos e corrida a pé. No quebra-mola, freie e passe devagar. Se errar a curva de moto, bicicleta ou patins, você cai: aperte Acelerar para levantar e ligar de novo. Se bater o carro, aperte Acelerar para pegar outro veículo. De carro ou moto, use Subir marcha e Descer marcha, de primeira até sexta: marcha baixa anda devagar e marcha alta corre mais. Na praia, ouça as ondas e o cheiro da maresia: Esquerda corre pela areia da praia e Direita segue pela rua ao lado da praia. Na feira livre, de moto ou bicicleta aperte o lado da feira para passar pelo meio dela e despistar a viatura; de carro não entra no meio da feira. De moto ou bicicleta, quando ouvir beco estreito, aperte o lado do beco para entrar: a viatura não passa e a polícia tem que arrodear e fazer a volta para tentar pegar você pelo outro lado, dando vantagem. No bloqueio policial, Esquerda volta por outra rua e Direita passa no meio da polícia. A polícia manda parar de vez em quando e pode atirar no pneu, no braço ou na perna. No caminho aparecem esconderijo para despistar, posto para trocar de veículo e pegar munição, oficina para consertar o pneu, linha do trem para esperar ou arriscar atravessar, ponte, túnel para sumir do helicóptero, dinheiro na rua para pegar e multidão para descer e se misturar fugindo a pé. O botão Descer e misturar na multidão faz isso a qualquer hora, a Bomba de fumaça, você tem vinte, explode e a polícia erra a direção e bate sem enxergar nada, e a Granada, também vinte, destrói a viatura. Dois tiros destroem a viatura. Se você descer e fugir a pé, a polícia vem a pé atrás, com outros de carro e moto por perto; de moto, a polícia vem de moto; de carro, vem de viatura. Os botões Atirar, Recarregar, Granada, Bomba de fumaça e Freio ficam juntinhos ao lado da curva para a direita. As curvas vêm mais longe, com mais reta, os becos não ficam um em cima do outro e os avisos chegam com antecedência e respiro, um de cada vez. O helicóptero vem desligado para não atrapalhar a narração; no final dos botões dá para ligar ou desligar. Quando chove, a pista fica escorregadia e derrapa na curva se estiver rápido demais. Chegue ao ponto de fuga antes que a polícia te pegue ou sua vida acabe. São dez cidades, cada vez com mais polícia.",22,Color.WHITE);
        botao("Voltar",v->menu());
    }
    void sobre(){ limpar(); titulo=texto("Sobre o criador",36,Color.YELLOW);
        info=texto("Criado por Marciano dos Santos, natural de Maceió, Alagoas. Pessoa com deficiência visual, pai de Evelyn, Lucas e Eloá. Formado em Análise de Sistemas e em Serviço Social, pós-graduado em Docência da Educação e especialista em acessibilidade.",22,Color.WHITE);
        botao("Falar no WhatsApp",v->{ try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/5582996550478"))); }catch(Exception e){ falar("Não consegui abrir o WhatsApp."); } });
        botao("Voltar",v->menu());
    }
    void iniciar(int f){ fase=f; veiculo=(f-1)%5; marcha=1; velocidade=0; distancia=0; meta=(int)((3500+f*700)*(veiculo==2?0.45:veiculo==3?0.4:veiculo==4?0.3:1.0)); caido=false; pneuFurado=false; bracoFeridoAte=0; pernaFeridaAte=0; quebraEm=1500+rnd.nextInt(700); quebraAvisado=false; bloqueioEm=3000+rnd.nextInt(900); bloqueioAvisado=false; becoEm=1900+rnd.nextInt(700); becoLado=rnd.nextBoolean()?1:-1; becoAvisado=false; policiaArrodeandoAte=0; praiaEm=2400+rnd.nextInt(700); praiaFim=0; naAreiaAte=0; praiaAvisado=false; praiaAtiva=false; feiraEm=3400+rnd.nextInt(900); feiraLado=rnd.nextBoolean()?1:-1; naFeiraAte=0; feiraAvisado=false; eventoIdx=rnd.nextInt(eventos.length); eventoTipo=eventos[eventoIdx%eventos.length]; eventoEm=1600+rnd.nextInt(600); eventoLado=rnd.nextBoolean()?1:-1; eventoAvisado=false; helicopteroLigado=prefs.getBoolean("helicoptero",false); proximoHeliAt=System.currentTimeMillis()+35000+rnd.nextInt(20000); fumacaProntaAt=0; chuvaEm=2600+rnd.nextInt(900); chuvaAte=0; chovendo=false; proximoPareAt=System.currentTimeMillis()+30000+rnd.nextInt(25000); proximoTiroPoliciaAt=System.currentTimeMillis()+25000+rnd.nextInt(20000); policia=240; vida=100; balas=10; bombas=20; granadas=20; pontos=0; estrelas=Math.min(5,1+f/3); viaturas=0; tirosNaViatura=0; viaturasAtras=1+(f-1)/3; proximoPonto=320+rnd.nextInt(280); pontoIdx=rnd.nextInt(pontosCidade.length); transitoEm=1250+rnd.nextInt(650); transitoTipo=rnd.nextInt(3); transitoLado=rnd.nextBoolean()?1:-1; transitoAvisado=false; proximaViaturaEm=1500; curvaEm=850+rnd.nextInt(550); curvaLado=rnd.nextBoolean()?1:-1; jogando=true; pausado=false;
        prefs.edit().putInt("fase",f).apply();
        telaJogo();
        falar("Fase "+f+", "+cidades[f-1]+". Você está de "+veiculos[veiculo]+". "+(veiculo<=1?"Primeira marcha. Suba a marcha para correr mais. ":"")+(viaturasAtras>1?viaturasAtras+" viaturas atrás! ":"A polícia está atrás. ")+"Acelerador automático ligado. Dez balas, vinte bombas de fumaça e vinte granadas. "+perseguidores()+" Fuja por "+meta+" metros!");
        iniciarSons(); loop();
    }
    void iniciarSons(){ pararSons();
        try{ AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            pool=new SoundPool.Builder().setMaxStreams(12).setAudioAttributes(aa).build();
            pool.setOnLoadCompleteListener((sp,id,status)->{ if(status==0){ poolPronto=true; tocarLoops(); } });
            idSirene=pool.load(this,R.raw.sirene_loop,1);
            idMotor=pool.load(this,somVeiculo(),1);
            idPistola=pool.load(this,R.raw.pistola,1);
            idExplosao=pool.load(this,R.raw.explosao,1);
            idOndas=pool.load(this,R.raw.ondas_loop,1);
            idFeira=pool.load(this,R.raw.feira_loop,1);
            idChuva=pool.load(this,R.raw.chuva,1);
        }catch(Exception e){}
    }
    void ondas(boolean ligar){ if(pool==null||!poolPronto) return;
        if(ligar && streamOndas==0 && idOndas!=0) streamOndas=pool.play(idOndas,0.5f,0.5f,1,-1,1.0f);
        if(!ligar && streamOndas!=0){ try{pool.stop(streamOndas);}catch(Exception e){} streamOndas=0; } }
    void somFeira(boolean ligar){ if(pool==null||!poolPronto) return;
        if(ligar && streamFeira==0 && idFeira!=0) streamFeira=pool.play(idFeira,0.4f,0.4f,1,-1,1.0f);
        if(!ligar && streamFeira!=0){ try{pool.stop(streamFeira);}catch(Exception e){} streamFeira=0; } }
    int somVeiculo(){ return veiculo==0?R.raw.carro_loop:veiculo==4?R.raw.passos:R.raw.moto_loop; }
    void trocarMotor(){ if(pool==null) return;
        if(streamMotor!=0){ try{pool.stop(streamMotor);}catch(Exception e){} streamMotor=0; }
        if(veiculo==2) return;
        idMotor=pool.load(this,somVeiculo(),1);
    }
    String emojiVeiculo(){ return veiculo==0?"🚗   🚓":veiculo==1?"🏍️   🚓":veiculo==2?"🚲   🚓":veiculo==3?"🛼   🚓":"🏃   🚓"; }
    void cair(String motivo){ caido=true; velocidade=0; marcha=1; vida-=12; som(R.raw.batida); vibrar(450); policia=Math.max(20,policia-50);
        String acao=veiculo==0?"O carro bateu feio! Aperte Acelerar para pegar outro veículo e fugir!":
            veiculo==1?"Você caiu da moto no chão! Aperte Acelerar para levantar e ligar a moto de novo!":
            veiculo==2?"Você caiu da bicicleta no chão! Aperte Acelerar para pegar a bicicleta e fugir!":
            veiculo==3?"Você caiu dos patins elétricos no chão! Aperte Acelerar para levantar e fugir!":
            "Você tropeçou e caiu no chão! Aperte Acelerar para levantar e correr!";
        falar(motivo+" "+acao+" Vida "+vida+". A polícia está chegando!"); novaCurva(); }
    void recuperar(){ caido=false; pneuFurado=false;
        if(veiculo==0){ int[] op={0,1,2,3}; veiculo=op[rnd.nextInt(op.length)]; trocarMotor(); cena.setText(emojiVeiculo());
            falar("Você pegou outro veículo: "+veiculos[veiculo]+"! Fugindo de novo!"); }
        else if(veiculo==1){ som(R.raw.buzina); falar("Você levantou, ligou a moto de novo e saiu fugindo!"); }
        else if(veiculo==2){ som(R.raw.campainha); falar("Você pegou a bicicleta e saiu pedalando fugindo!"); }
        else if(veiculo==3){ som(R.raw.campainha); falar("Você levantou nos patins elétricos e saiu fugindo!"); }
        else { som(R.raw.passos); falar("Você levantou e saiu correndo a pé!"); }
        velocidade=Math.min(cruzeiro(),veiculo>=2?15:45); atualizarInfo(); }
    void telaJogo(){ limpar();
        titulo=texto("Fase "+fase+": "+cidades[fase-1],32,Color.YELLOW);
        cena=texto(emojiVeiculo(),44,Color.WHITE);
        cena.setContentDescription("Você fugindo da viatura em "+cidades[fase-1]);
        info=texto("",22,Color.WHITE); atualizarInfo();
        botao("Acelerar",v->acelerar());
        LinearLayout linhaMarcha=new LinearLayout(this); linhaMarcha.setOrientation(LinearLayout.HORIZONTAL); root.addView(linhaMarcha);
        Button sobe=new Button(this); sobe.setText("Subir marcha"); sobe.setContentDescription("Subir marcha, de primeira até sexta"); sobe.setTextSize(24); sobe.setMinHeight(120);
        sobe.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1)); sobe.setOnClickListener(v->mudarMarcha(1)); linhaMarcha.addView(sobe);
        Button desce=new Button(this); desce.setText("Descer marcha"); desce.setContentDescription("Descer marcha, até a primeira"); desce.setTextSize(24); desce.setMinHeight(120);
        desce.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1)); desce.setOnClickListener(v->mudarMarcha(-1)); linhaMarcha.addView(desce);
        LinearLayout linha=new LinearLayout(this); linha.setOrientation(LinearLayout.HORIZONTAL); root.addView(linha);
        Button esq=new Button(this); esq.setText("Esquerda"); esq.setContentDescription("Curva para a esquerda"); esq.setTextSize(24); esq.setMinHeight(120);
        esq.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1)); esq.setOnClickListener(v->curva(-1)); linha.addView(esq);
        Button dir=new Button(this); dir.setText("Direita"); dir.setContentDescription("Curva para a direita"); dir.setTextSize(24); dir.setMinHeight(120);
        dir.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1)); dir.setOnClickListener(v->curva(1)); linha.addView(dir);
        // Botões de ação juntinhos, logo ao lado da curva para a direita
        LinearLayout acoes=new LinearLayout(this); acoes.setOrientation(LinearLayout.VERTICAL);
        acoes.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1.25f)); linha.addView(acoes);
        String[] nomesAcao={"Atirar na polícia","Recarregar","Granada","Bomba de fumaça","Freio"};
        for(String nomeAcao:nomesAcao){ Button ba=new Button(this); ba.setText(nomeAcao); ba.setContentDescription(nomeAcao);
            ba.setTextSize(21); ba.setMinHeight(96); ba.setAllCaps(false);
            LinearLayout.LayoutParams pa=new LinearLayout.LayoutParams(-1,-2); pa.setMargins(4,4,0,4); ba.setLayoutParams(pa);
            if(nomeAcao.startsWith("Atirar")) ba.setOnClickListener(v->atirar());
            else if(nomeAcao.equals("Recarregar")) ba.setOnClickListener(v->recarregar());
            else if(nomeAcao.equals("Granada")) ba.setOnClickListener(v->granada());
            else if(nomeAcao.equals("Bomba de fumaça")) ba.setOnClickListener(v->fumaca());
            else ba.setOnClickListener(v->frear());
            acoes.addView(ba); }
        botao("Trocar de veículo",v->trocarVeiculo());
        botao("Descer e misturar na multidão",v->multidao());
        botao("Situação",v->situacao());
        botao("Pausar",v->{ pausado=!pausado; falar(pausado?"Pausado.":"Valendo!"); if(pool!=null){ if(pausado) pool.autoPause(); else pool.autoResume(); } });
        botao("Sair para o menu",v->menu());
        Button btnHeli=botao(helicopteroLigado?"Helicóptero: ligado":"Helicóptero: desligado",v->{});
        btnHeli.setOnClickListener(v->{ helicopteroLigado=!helicopteroLigado; prefs.edit().putBoolean("helicoptero",helicopteroLigado).apply(); String rotulo=helicopteroLigado?"Helicóptero: ligado":"Helicóptero: desligado"; btnHeli.setText(rotulo); btnHeli.setContentDescription(rotulo); if(helicopteroLigado) proximoHeliAt=System.currentTimeMillis()+20000; falar(helicopteroLigado?"Helicóptero ligado.":"Helicóptero desligado. Ele não vai atrapalhar a narração."); });
    }
    void atualizarInfo(){ if(info!=null) info.setText((veiculo<=1?marcha+"ª marcha. ":"")+"Velocidade "+velocidade+" por hora. Polícia a "+policia+" metros. Faltam "+Math.max(0,meta-distancia)+" metros. Vida "+vida+". Balas "+balas+"."); }
    int tetoMarcha(){ if(veiculo>1) return velMaxBase();
        int[] carro={0,40,70,100,130,160,180}; int[] moto={0,45,80,115,150,185,220};
        return veiculo==0?carro[marcha]:moto[marcha]; }
    int velMaxBase(){ return veiculo==0?180:veiculo==1?220:veiculo==2?45:veiculo==3?38:30; }
    void mudarMarcha(int d){ if(!jogando||pausado) return;
        if(veiculo>1){ falar("Marcha só no carro e na moto. Você está de "+veiculos[veiculo]+"."); return; }
        int nova=Math.max(1,Math.min(6,marcha+d));
        if(nova==marcha){ falar(marcha==6?"Já está na sexta marcha, a última!":"Já está na primeira marcha!"); return; }
        marcha=nova; som(veiculo==0?R.raw.buzina:R.raw.campainha); vibrar(70);
        String[] nomes={"","Primeira","Segunda","Terceira","Quarta","Quinta","Sexta"};
        falar(nomes[marcha]+" marcha!"); atualizarInfo(); }
    int velMax(){ int m=Math.min(velMaxBase(),tetoMarcha()); if(pneuFurado) m/=2; return m; }
    void acelerar(){ if(!jogando||pausado) return; if(caido){ recuperar(); return; }
        velocidade=Math.min(velMax(),velocidade+(veiculo>=2?8:25));
        if(veiculo==2||veiculo==3) som(R.raw.campainha); else if(veiculo==4) som(R.raw.passos); else som(R.raw.buzina);
        falar("Acelerando, "+velocidade+" por hora."); atualizarInfo(); }
    void frear(){ if(!jogando||pausado) return; velocidade=Math.max(0,velocidade-40); som(R.raw.freada); falar("Freando, "+velocidade+" por hora."); atualizarInfo(); }
    void curva(int lado){ if(!jogando||pausado) return;
        if(eventoAvisado && distancia>=eventoEm-540 && distancia<eventoEm+80){ resolverEvento(lado); return; }
        if(bloqueioAvisado && distancia>=bloqueioEm-580 && distancia<bloqueioEm+80){
            bloqueioAvisado=false;
            if(lado<0){ meta+=350; policia=Math.min(550,policia+130); pontos+=100; som(R.raw.freada);
                falar("Você voltou e pegou outra rua! Despistou a polícia um pouco, mas o caminho ficou mais longo."); }
            else { int chance=velocidade>=100?65:velocidade>=50?50:35;
                if(rnd.nextInt(100)<chance){ pontos+=300; policia=Math.min(550,policia+90); som(R.raw.buzina); vibrar(150);
                    falar("Você passou no meio da polícia! Que coragem! Eles ficaram para trás!"); }
                else { vida-=8; somTiro(); cair("A polícia atirou e você bateu no bloqueio!"); checarFim(); atualizarInfo(); return; } }
            bloqueioEm=distancia+1900+rnd.nextInt(900); atualizarInfo(); checarFim(); return;
        }
        if(praiaAvisado && distancia>=praiaEm-520 && distancia<praiaEm+80){
            praiaAvisado=false; praiaAtiva=true; praiaFim=praiaEm+650; ondas(true);
            if(lado<0){ naAreiaAte=praiaFim; pontos+=150; policia=Math.min(600,policia+70); vibrar(140);
                falar("Você entrou na areia da praia fugindo! Ouve as ondas? Sente o cheiro da maresia? Na areia anda mais devagar, mas a polícia também fica para trás!"); }
            else falar("Você seguiu pela rua ao lado da praia. Ouve as ondas? Sente o cheiro da maresia? A praia está do seu lado!");
            praiaEm=distancia+2200+rnd.nextInt(900); atualizarInfo(); checarFim(); return;
        }
        if(feiraAvisado && distancia>=feiraEm-520 && distancia<feiraEm+80){
            feiraAvisado=false;
            if(lado==feiraLado && veiculo!=0){ naFeiraAte=feiraEm+550; pontos+=200; policia=Math.min(600,policia+150);
                policiaArrodeandoAte=System.currentTimeMillis()+12000;
                proximoTiroPoliciaAt=Math.max(proximoTiroPoliciaAt,policiaArrodeandoAte+3000);
                somFeira(true); som(veiculo==1?R.raw.buzina:R.raw.campainha); vibrar(160);
                falar("Você entrou pelo meio da feira livre! Passando entre as barracas! A viatura não entra na feira e vai ter que arrodear para tentar te pegar do outro lado!"); }
            else if(veiculo==0) falar("De carro não entra no meio da feira livre! Você seguiu pela rua e a polícia continua atrás!");
            else falar("Você não entrou na feira e seguiu pela rua. A polícia continua atrás!");
            feiraEm=distancia+4300+rnd.nextInt(1200); feiraLado=rnd.nextBoolean()?1:-1;
            atualizarInfo(); checarFim(); return;
        }
        if(becoAvisado && distancia>=becoEm-520 && distancia<becoEm+80){
            becoAvisado=false;
            if(lado==becoLado && (veiculo==1 || veiculo==2)){
                pontos+=200; policia=Math.min(600,policia+190); policiaArrodeandoAte=System.currentTimeMillis()+14000;
                proximoTiroPoliciaAt=Math.max(proximoTiroPoliciaAt,policiaArrodeandoAte+3000);
                som(veiculo==1?R.raw.buzina:R.raw.campainha); vibrar(160);
                falar("Você entrou no beco estreito! A viatura não passou! A polícia ficou para trás e vai ter que arrodear, fazer a volta para tentar te pegar pelo outro lado. Aproveita a vantagem! Polícia a "+policia+" metros.");
            } else {
                falar("Você não entrou no beco e seguiu pela rua. A polícia continua atrás!");
            }
            becoEm=distancia+2400+rnd.nextInt(1000); becoLado=rnd.nextBoolean()?1:-1;
            atualizarInfo(); checarFim(); return;
        }
        if(transitoAvisado && distancia>=transitoEm-340 && distancia<transitoEm+70){
            transitoAvisado=false;
            if(lado==-transitoLado){ pontos+=150; som(transitoTipo==2?R.raw.campainha:R.raw.buzina); vibrar(90); falar("Cortou bonito! Passou raspando."); }
            else { vida-=12; velocidade=Math.max(0,velocidade-45); som(R.raw.dano); vibrar(320); falar("Bateu no trânsito! Vida "+vida+"."); }
            novoTransito(); atualizarInfo(); checarFim(); return;
        }
        if(curvaEm>0 && distancia>=curvaEm-500 && distancia<curvaEm+80){
            if(lado==curvaLado && chovendo && velocidade>90 && rnd.nextInt(100)<45){ vida-=8; velocidade=Math.max(0,velocidade-55); som(R.raw.freada); vibrar(300); falar("Pista escorregadia da chuva! Você derrapou na curva! Vida "+vida+"."); novaCurva(); } else if(lado==curvaLado){ pontos+=100; distancia=curvaEm+81; falar("Curva feita! Muito bem."); novaCurva(); }
            else { cair("Curva errada!"); }
        } else falar(lado<0?"Virando para a esquerda.":"Virando para a direita.");
        atualizarInfo(); checarFim();
    }
    void novaCurva(){ retaLonga=rnd.nextInt(4)!=0; curvaEm=distancia+(retaLonga?1250+rnd.nextInt(700):850+rnd.nextInt(500)); curvaLado=rnd.nextBoolean()?1:-1; }
    void novoTransito(){ transitoEm=distancia+1300+rnd.nextInt(800); transitoTipo=rnd.nextInt(3); transitoLado=rnd.nextBoolean()?1:-1; transitoAvisado=false; }
    void somTiro(){ if(pool!=null && poolPronto && idPistola!=0) pool.play(idPistola,1f,1f,5,0,1f); else som(R.raw.pistola); }
    void somExplosao(){ if(pool!=null && poolPronto && idExplosao!=0) pool.play(idExplosao,1f,1f,6,0,1f); else som(R.raw.explosao); }
    void atirar(){ if(!jogando||pausado) return;
        if(balas<=0){ falar("Sem bala! Aperte Recarregar."); return; }
        balas--; somTiro(); vibrar(60);
        // chance de acertar: policia perto acerta quase sempre, longe erra mais
        int chance = policia<150?90 : policia<300?80 : policia<450?65 : 40; if(System.currentTimeMillis()<bracoFeridoAte) chance-=25;
        if(rnd.nextInt(100)<chance){
            tirosNaViatura++; pontos+=50; policia=Math.min(420,policia+30+rnd.nextInt(30));
            if(tirosNaViatura>=2){
                tirosNaViatura=0; viaturas++; viaturasAtras--; somExplosao(); vibrar(400); pontos+=250;
                if(viaturasAtras>0){ policia=260; falar("Acertou! A "+nomePolicia()+" foi destruída! Ainda tem "+viaturasAtras+(viaturasAtras==1?" viatura":" viaturas")+" atrás! Balas "+balas+"."); }
                else { viaturasAtras=1; policia=340; falar("Acertou! A "+nomePolicia()+" foi destruída! Respira... outra polícia entrou atrás! Balas "+balas+"."); }
                tocarLoops();
            } else {
                int faltam=2-tirosNaViatura;
                falar("Acertou a "+nomePolicia()+"! Mais um tiro e ela é destruída! Balas "+balas+".");
            }
        } else {
            falar(policia>=450?"Errou! A polícia está longe. Balas "+balas+".":"Errou! A bala passou raspando na polícia. Balas "+balas+".");
        }
        if(balas==0) falar("Acabou a bala! Recarregue!");
        atualizarInfo();
    }
    void recarregar(){ if(!jogando||pausado) return; balas=10; som(R.raw.recarga); falar("Recarregado. Dez balas."); atualizarInfo(); }
    void trocarVeiculo(){ if(!jogando||pausado) return; veiculo=(veiculo+1)%5; marcha=1; caido=false; pneuFurado=false; velocidade=Math.min(velocidade,velMax()); trocarMotor();
        cena.setText(emojiVeiculo());
        if(veiculo==2||veiculo==3) som(R.raw.campainha); else if(veiculo==4) som(R.raw.passos);
        if((veiculo==1||veiculo==2) && becoEm<distancia+500){ becoEm=distancia+1100+rnd.nextInt(600); becoLado=rnd.nextBoolean()?1:-1; becoAvisado=false; }
        falar("Agora você está de "+veiculos[veiculo]+". "+perseguidores()+(veiculo<=1?" Primeira marcha.":"")+((veiculo==1||veiculo==2)?" Fique de ouvido: beco estreito despista a polícia.":"")); atualizarInfo(); }
    void multidao(){ if(!jogando||pausado||caido) return;
        veiculo=4; marcha=1; pneuFurado=false; trocarMotor(); cena.setText(emojiVeiculo());
        policia=Math.min(600,policia+160); policiaArrodeandoAte=System.currentTimeMillis()+9000;
        proximoTiroPoliciaAt=Math.max(proximoTiroPoliciaAt,policiaArrodeandoAte+3000);
        somFeira(true); handler.postDelayed(()->{ if(distancia>=naFeiraAte) somFeira(false); },9000);
        pontos+=150; vibrar(160);
        falar("Você desceu do veículo e se misturou no meio da multidão, fugindo a pé! A polícia perdeu você de vista no meio do povo! Agora a polícia vem a pé atrás, com outros de carro e moto por perto! Polícia a "+policia+" metros."); atualizarInfo(); }
    void fumaca(){ if(!jogando||pausado||caido) return;
        if(bombas<=0){ falar("Acabaram as bombas de fumaça!"); return; }
        bombas--; long agora=System.currentTimeMillis();
        policia=Math.min(600,policia+210); policiaArrodeandoAte=agora+11000;
        proximoTiroPoliciaAt=Math.max(proximoTiroPoliciaAt,policiaArrodeandoAte+3000);
        proximoHeliAt=Math.max(proximoHeliAt,agora+30000); estrelas=Math.max(1,estrelas-1);
        somExplosao(); som(R.raw.freada); vibrar(280); pontos+=200;
        falarUrgente("Bomba de fumaça! Explodiu e cobriu tudo de fumaça! A polícia não enxerga nada, errou a direção e bateu! Restam "+bombas+" bombas. Polícia a "+policia+" metros."); atualizarInfo(); }
    void granada(){ if(!jogando||pausado||caido) return;
        if(granadas<=0){ falar("Acabaram as granadas!"); return; }
        granadas--; somExplosao(); vibrar(450); pontos+=300; tirosNaViatura=0; viaturas++; viaturasAtras--;
        if(viaturasAtras>0){ policia=270; falarUrgente("Granada! A "+nomePolicia()+" foi destruída na explosão! Ainda tem "+viaturasAtras+(viaturasAtras==1?" polícia":" polícias")+" atrás! Restam "+granadas+" granadas."); }
        else { viaturasAtras=1; policia=350; falarUrgente("Granada! A "+nomePolicia()+" foi destruída na explosão! Respira... outra polícia entrou atrás! Restam "+granadas+" granadas."); }
        tocarLoops(); atualizarInfo(); }
    String nomeEvento(){ switch(eventoTipo){case 1:return "Esconderijo";case 2:return "Posto de gasolina";case 3:return "Oficina";case 4:return "Linha do trem";case 5:return "Ponte";case 6:return "Túnel";case 7:return "Dinheiro na rua";default:return "Multidão";} }
    void proximoEvento(){ eventoIdx++; eventoTipo=eventos[eventoIdx%eventos.length]; eventoEm=distancia+1700+rnd.nextInt(800); eventoLado=rnd.nextBoolean()?1:-1; eventoAvisado=false; }
    void resolverEvento(int lado){ int t=eventoTipo; boolean entrou=lado==eventoLado; eventoAvisado=false;
        if(t==1){ if(entrou){ policia=Math.min(600,policia+220); policiaArrodeandoAte=System.currentTimeMillis()+12000; estrelas=Math.max(1,estrelas-1); pontos+=200; falar("Você entrou no esconderijo e despistou a polícia! Eles passaram direto! Procurado com "+estrelas+" estrelas."); } else falar("Você passou do esconderijo e seguiu fugindo."); }
        else if(t==2){ if(entrou){ balas=10; bombas=20; granadas=20; vida=Math.min(100,vida+15); pneuFurado=false; int[] op={0,1,2,3}; veiculo=op[rnd.nextInt(op.length)]; marcha=1; trocarMotor(); cena.setText(emojiVeiculo()); som(R.raw.recarga); falar("Você parou no posto, trocou de veículo para "+veiculos[veiculo]+", pegou munição e encheu o tanque! Dez balas, vinte bombas de fumaça e vinte granadas! "+perseguidores()); } else falar("Você passou do posto e seguiu fugindo."); }
        else if(t==3){ if(entrou){ pneuFurado=false; vida=Math.min(100,vida+25); som(R.raw.buzina); falar("Na oficina consertaram o pneu e arrumaram o veículo! Vida "+vida+"."); } else falar("Você passou da oficina e seguiu fugindo."); }
        else if(t==4){ som(R.raw.trem); if(!entrou){ policia=Math.max(30,policia-60); pontos+=100; falar("Você esperou o trem passar na linha! O trem bloqueou a polícia atrás, mas ela chegou mais perto."); } else if(rnd.nextInt(100)<70){ pontos+=300; policia=Math.min(600,policia+180); vibrar(200); falar("Você atravessou a linha na frente do trem! Que coragem! O trem passou e bloqueou a polícia!"); } else { vida-=15; velocidade=0; som(R.raw.batida); falar("Você quase bateu no trem e teve que frear tudo! Vida "+vida+"."); } }
        else if(t==5){ if(entrou){ policia=Math.min(600,policia+130); pontos+=150; falar("Você atravessou a ponte fugindo! A polícia ficou para trás na ponte!"); } else falar("Você seguiu pela rua e não pegou a ponte."); }
        else if(t==6){ if(entrou){ policia=Math.min(600,policia+150); proximoHeliAt=Math.max(proximoHeliAt,System.currentTimeMillis()+40000); pontos+=150; falar("Você entrou no túnel! Lá dentro o helicóptero não vê você e a polícia perdeu o rastro!"); } else falar("Você seguiu pela rua e não entrou no túnel."); }
        else if(t==7){ if(entrou){ pontos+=400; som(R.raw.dinheiro); falar("Você pegou o dinheiro espalhado na rua fugindo! Mais quatrocentos pontos!"); } else falar("Você passou do dinheiro e seguiu fugindo."); }
        else { if(entrou){ multidao(); } else falar("Você passou da multidão e seguiu no veículo."); }
        proximoEvento(); atualizarInfo(); checarFim(); }
    void situacao(){ falar("Fase "+fase+", "+cidades[fase-1]+", de "+veiculos[veiculo]+". "+(veiculo<=1?marcha+"ª marcha. ":"")+"Velocidade "+velocidade+" por hora. Polícia a "+policia+" metros. Faltam "+Math.max(0,meta-distancia)+" metros. Vida "+vida+". Balas "+balas+". "+viaturasAtras+(viaturasAtras==1?" viatura":" viaturas")+" atrás. Procurado com "+estrelas+" estrelas. Pontos "+pontos+"."); }
    void loop(){ pararLoop();
        handler.postDelayed(new Runnable(){ public void run(){ if(!jogando) return; if(!pausado) passo(); loop(); } },1000);
    }
    int cruzeiro(){ int c=veiculo==0?130:veiculo==1?155:veiculo==2?38:veiculo==3?32:24;
        if(distancia<naAreiaAte) c=veiculo==0?55:veiculo==1?70:veiculo==2?25:veiculo==3?18:18;
        if(distancia<naFeiraAte) c=Math.min(c,veiculo==1?45:25);
        if(veiculo<=1) c=Math.min(c,tetoMarcha());
        if(chovendo) c=(int)(c*0.8); if(pneuFurado) c/=2; if(System.currentTimeMillis()<pernaFeridaAte && veiculo>=2) c=Math.max(10,c-10); return c; }
    void passo(){
        if(caido){ velocidade=0; policia=Math.max(0,policia-(10+fase*2)); atualizarInfo(); checarFim(); return; }
        if(velocidade<cruzeiro()) velocidade=Math.min(cruzeiro(),velocidade+(veiculo>=2?4:14));
        if(velocidade>velMax()) velocidade=velMax();
        int avanco=velocidade/4; distancia+=avanco; pontos+=avanco/10;
        int persegue=veiculo>=2?6+fase:18+fase*3+estrelas*4;
        if(System.currentTimeMillis()<policiaArrodeandoAte) policia+=10;
        else if(velocidade<cruzeiro()/2) policia-=persegue; else if(velocidade<cruzeiro()) policia-=persegue/2; else policia+=8;
        policia=Math.max(0,Math.min(600,policia));
        if(pool!=null && poolPronto){ float vol=policia<120?0.95f:policia<250?0.6f:0.35f;
            if(streamSirene!=0) pool.setVolume(streamSirene,vol,vol);
            if(streamSirene2!=0) pool.setVolume(streamSirene2,vol*0.45f,vol*0.65f);
            if(streamMotor!=0) pool.setRate(streamMotor,Math.max(0.75f,Math.min(1.6f,0.8f+velocidade/220f))); }
        long agora=System.currentTimeMillis();
        if(curvaEm>0 && distancia>=curvaEm-480 && distancia<curvaEm && agora-ultimoAviso>3500){ ultimoAviso=agora;
            falarUrgente("Curva para a "+(curvaLado<0?"esquerda":"direita")+" em "+(curvaEm-distancia)+" metros!"); vibrar(150); }
        else if(curvaEm>0 && distancia>=curvaEm+80){ cair("Passou direto na curva!"); }
        else if(policia<90 && agora-ultimoAviso>6000 && !perigoAtivo()){ ultimoAviso=agora; falar("A polícia está colada! Atire ou faça a curva!"); vibrar(200); }
        // trânsito: carros passando e contramão para desviar/cortar
        if(!transitoAvisado && distancia>=transitoEm-460 && distancia<transitoEm){
            if(perigoAtivo()||(curvaEm>0 && Math.abs(curvaEm-distancia)<700)){ transitoEm=distancia+900; }
            else { transitoAvisado=true; som(transitoTipo==2?R.raw.campainha:R.raw.buzina); vibrar(180);
                String ladoV=transitoLado<0?"esquerda":"direita", ladoD=transitoLado<0?"direita":"esquerda";
                if(transitoTipo==0) falar("Carro lento à frente pela "+ladoV+"! Corte para a "+ladoD+"!");
                else if(transitoTipo==1) falar("Carro na contramão vindo pela "+ladoV+"! Desvie para a "+ladoD+"!");
                else falar("Moto na contramão vindo pela "+ladoV+"! Desvie para a "+ladoD+"!");
            }
        } else if(transitoAvisado && distancia>=transitoEm+70){ transitoAvisado=false; vida-=12; velocidade=Math.max(0,velocidade-45); som(R.raw.dano); vibrar(320); falar("Bateu no trânsito! Vida "+vida+"."); novoTransito(); }
        // praia: ondas, maresia, areia ou rua ao lado
        if(!praiaAvisado && !praiaAtiva && distancia>=praiaEm-520 && distancia<praiaEm){
            if((curvaEm>0 && Math.abs(curvaEm-distancia)<700) || transitoAvisado || bloqueioAvisado || quebraAvisado || becoAvisado || feiraAvisado) praiaEm=distancia+1000;
            else { praiaAvisado=true; ondas(true); vibrar(160);
                falar("Praia à frente! Ondas e maresia! Esquerda: areia. Direita: rua ao lado!"); }
        } else if(praiaAvisado && distancia>=praiaEm+80){
            praiaAvisado=false; praiaAtiva=true; praiaFim=praiaEm+650; ondas(true);
            falar("Você passou ao lado da praia ouvindo as ondas, com o cheiro da maresia no ar!");
            praiaEm=distancia+2200+rnd.nextInt(900);
        }
        if(praiaAtiva && distancia>=praiaFim){ praiaAtiva=false; naAreiaAte=0; ondas(false);
            falarFila("Você saiu da praia e voltou para as ruas da cidade."); }
        // feira livre: moto/bicicleta entram, carro nao
        if(!feiraAvisado && distancia>=feiraEm-520 && distancia<feiraEm){
            if((curvaEm>0 && Math.abs(curvaEm-distancia)<700) || transitoAvisado || bloqueioAvisado || quebraAvisado || becoAvisado || praiaAvisado) feiraEm=distancia+1100;
            else { feiraAvisado=true; vibrar(180);
                if(veiculo==0) falar("Feira à frente! De carro, siga pela rua!");
                else falar("Feira livre à "+(feiraLado<0?"esquerda":"direita")+"! Aperte "+(feiraLado<0?"Esquerda":"Direita")+" para fugir pelo meio da feira, entre as barracas! A viatura não passa por lá!"); }
        } else if(feiraAvisado && distancia>=feiraEm+80){
            feiraAvisado=false;
            falar(veiculo==0?"Você passou ao lado da feira livre. De carro não entra no meio da feira.":"Você passou da feira livre e seguiu pela rua. A polícia continua atrás!");
            feiraEm=distancia+4300+rnd.nextInt(1200); feiraLado=rnd.nextBoolean()?1:-1;
        }
        if(naFeiraAte>0 && distancia>=naFeiraAte){ naFeiraAte=0; somFeira(false);
            falarFila("Você saiu do meio da feira livre! Que doideira!"); }
        // beco estreito: só moto e bicicleta passam, viatura tem que arrodear
        if(policiaArrodeandoAte>0 && agora>=policiaArrodeandoAte){ policiaArrodeandoAte=0;
            falarFila("A polícia fez a volta e apareceu pelo outro lado! Ela voltou atrás de você, mas você ganhou distância no beco!"); }
        if((veiculo==1 || veiculo==2) && !becoAvisado && distancia>=becoEm-520 && distancia<becoEm){
            if((curvaEm>0 && Math.abs(curvaEm-distancia)<700) || transitoAvisado || bloqueioAvisado || quebraAvisado || praiaAvisado || feiraAvisado || eventoAvisado) becoEm=distancia+1200;
            else { becoAvisado=true; som(veiculo==1?R.raw.buzina:R.raw.campainha); vibrar(200);
                falar("Beco à "+(becoLado<0?"esquerda":"direita")+"! Aperte "+(becoLado<0?"Esquerda":"Direita")+"! Viatura não passa!"); }
        } else if(becoAvisado && distancia>=becoEm+80){
            becoAvisado=false; falar("Você passou do beco e seguiu pela rua. A polícia continua atrás!");
            becoEm=distancia+2400+rnd.nextInt(1000); becoLado=rnd.nextBoolean()?1:-1;
        }
        // quebra-mola: passar devagar por cima
        if(!quebraAvisado && distancia>=quebraEm-460 && distancia<quebraEm){
            if((curvaEm>0 && Math.abs(curvaEm-distancia)<700) || transitoAvisado || bloqueioAvisado || becoAvisado || praiaAvisado || feiraAvisado || eventoAvisado) quebraEm=distancia+1000;
            else { quebraAvisado=true; vibrar(140);
                falar(veiculo==4?"Quebra-mola! Pule correndo!":"Quebra-mola! Freie e passe devagar!"); }
        } else if(quebraAvisado && distancia>=quebraEm){
            quebraAvisado=false; som(R.raw.quebramola); vibrar(200);
            int limite=veiculo==0?60:veiculo==1?50:veiculo==2?30:veiculo==3?22:99;
            if(veiculo==4){ pontos+=80; falar("Você pulou o quebra-mola correndo!"); }
            else if(velocidade<=limite){ pontos+=80; falar("Passou pelo quebra-mola devagarinho. Muito bem!"); }
            else { vida-=8; velocidade=Math.max(0,velocidade-45); som(R.raw.batida); vibrar(350);
                falar("Passou voando no quebra-mola e bateu forte! Vida "+vida+"."); }
            quebraEm=distancia+1600+rnd.nextInt(800);
        }
        // bloqueio policial: voltar ou passar no meio
        if(!bloqueioAvisado && distancia>=bloqueioEm-580 && distancia<bloqueioEm){
            if((curvaEm>0 && Math.abs(curvaEm-distancia)<750) || transitoAvisado || quebraAvisado || becoAvisado || praiaAvisado || feiraAvisado || eventoAvisado) bloqueioEm=distancia+1200;
            else { bloqueioAvisado=true; som(R.raw.buzina); vibrar(260);
                falar("Bloqueio à frente! Esquerda: outra rua. Direita: pelo meio da polícia!"); }
        } else if(bloqueioAvisado && distancia>=bloqueioEm+80){
            bloqueioAvisado=false; vida-=8; somTiro(); bloqueioEm=distancia+1900+rnd.nextInt(900);
            cair("Você bateu no bloqueio policial!"); atualizarInfo(); checarFim(); return;
        }
        // polícia mandando parar, de vez em quando
        if(agora>=proximoPareAt){ proximoPareAt=agora+40000+rnd.nextInt(35000);
            if(policia<380 && agora>=policiaArrodeandoAte && !transitoAvisado && !bloqueioAvisado && !quebraAvisado && !becoAvisado)
                falarFila("Alto-falante da polícia: Pare! Pare aí!"); }
        // polícia atirando: pneu, braço ou perna
        if(agora>=proximoTiroPoliciaAt){ proximoTiroPoliciaAt=agora+22000+rnd.nextInt(18000);
            if(policia<230 && viaturasAtras>0 && !bloqueioAvisado){
                somTiro(); vibrar(120);
                int alvo=rnd.nextInt(100);
                if(alvo<30) falar("A polícia atirou e errou! A bala passou raspando!");
                else if(alvo<55 && veiculo<=3 && !pneuFurado){ pneuFurado=true; velocidade=Math.min(velocidade,velMax());
                    falar("A polícia atirou e furou o pneu! Você ficou lento. Troque de veículo ou pegue outro!"); }
                else if(alvo<78){ vida-=8; bracoFeridoAte=agora+30000;
                    falar("A polícia atirou e pegou no seu braço! Vida "+vida+". Atirar ficou mais difícil por um tempo."); }
                else { vida-=8; pernaFeridaAte=agora+30000;
                    falar("A polícia atirou e pegou na sua perna! Vida "+vida+"."); }
            } }
        // eventos: esconderijo, posto, oficina, trem, ponte, túnel, dinheiro, multidão
        if(!eventoAvisado && distancia>=eventoEm-540 && distancia<eventoEm){
            if((curvaEm>0 && Math.abs(curvaEm-distancia)<700) || transitoAvisado || bloqueioAvisado || quebraAvisado || becoAvisado || praiaAvisado || feiraAvisado) eventoEm=distancia+1100;
            else { eventoAvisado=true; vibrar(190); String ladoE=eventoLado<0?"esquerda":"direita", aperte=eventoLado<0?"Esquerda":"Direita", outro=eventoLado<0?"Direita":"Esquerda";
                if(eventoTipo==1) falar("Esconderijo à "+ladoE+"! Aperte "+aperte+" para entrar e despistar a polícia, ou "+outro+" para seguir fugindo!");
                else if(eventoTipo==2) falar("Posto de gasolina à "+ladoE+"! Aperte "+aperte+" para trocar de veículo e pegar munição, ou "+outro+" para seguir!");
                else if(eventoTipo==3) falar("Oficina à "+ladoE+"! Aperte "+aperte+" para consertar o pneu e o veículo, ou "+outro+" para seguir!");
                else if(eventoTipo==4){ som(R.raw.trem); falar("Linha do trem à frente, o trem está vindo! Aperte "+aperte+" para arriscar atravessar na frente do trem, ou "+outro+" para esperar ele passar!"); }
                else if(eventoTipo==5) falar("Ponte à "+ladoE+"! Aperte "+aperte+" para atravessar a ponte fugindo, ou "+outro+" para seguir pela rua!");
                else if(eventoTipo==6) falar("Túnel à "+ladoE+"! Aperte "+aperte+" para entrar no túnel e sumir do helicóptero, ou "+outro+" para seguir pela rua!");
                else if(eventoTipo==7) falar("Dinheiro espalhado na rua à "+ladoE+"! Aperte "+aperte+" para pegar o dinheiro fugindo!");
                else falar("Multidão à "+ladoE+"! Aperte "+aperte+" para descer do veículo e se misturar no meio da multidão fugindo a pé, ou "+outro+" para seguir no veículo!");
            }
        } else if(eventoAvisado && distancia>=eventoEm+80){ eventoAvisado=false; falar("Você passou de "+nomeEvento().toLowerCase()+" e seguiu fugindo."); proximoEvento(); }
        // chuva: pista escorregadia
        if(!chovendo && distancia>=chuvaEm){ chovendo=true; chuvaAte=agora+45000;
            if(pool!=null && poolPronto && idChuva!=0 && streamChuva==0) streamChuva=pool.play(idChuva,0.45f,0.45f,1,-1,1.0f);
            falarFila("Começou a chover! A pista ficou escorregadia, cuidado nas curvas!"); }
        if(chovendo && agora>=chuvaAte){ chovendo=false; chuvaEm=distancia+3200+rnd.nextInt(1200);
            if(pool!=null && streamChuva!=0){ try{pool.stop(streamChuva);}catch(Exception e){} streamChuva=0; }
            falarFila("A chuva passou e a pista secou."); }
        // helicóptero filmando, fuga na televisão
        if(helicopteroLigado && agora>=proximoHeliAt){ proximoHeliAt=agora+55000+rnd.nextInt(30000);
            if(agora>=policiaArrodeandoAte && !bloqueioAvisado){ som(R.raw.helicoptero); policia=Math.max(30,policia-40);
                falarFila("Helicóptero lá em cima filmando a fuga! Você está passando na televisão! O holofote está em você, a polícia sabe onde você está!"); } }
        // cidade viva: pontos falados
        if(distancia>=proximoPonto){
            if(perigoAtivo()) proximoPonto=distancia+350;
            else { falarFila("Você passou "+pontosCidade[pontoIdx%pontosCidade.length]+"."); pontoIdx++; proximoPonto=distancia+650+rnd.nextInt(450); }
        }
        // mais viaturas com o tempo
        if(distancia>=proximaViaturaEm && viaturasAtras<5 && !perigoAtivo()){ viaturasAtras++; proximaViaturaEm=distancia+1500; estrelas=Math.min(5,estrelas+1); tocarLoops(); falar("Mais uma polícia entrou atrás, "+nomePolicia()+"! Agora são "+viaturasAtras+" viaturas! Procurado com "+estrelas+" estrelas!"); vibrar(220); }
        atualizarInfo(); checarFim();
    }
    void checarFim(){ if(!jogando) return;
        if(distancia>=meta){ jogando=false; pararLoop(); pararSons(); som(R.raw.vitoria); som(R.raw.aplausos);
            int liberada=Math.max(prefs.getInt("liberada",1),Math.min(10,fase+1)); prefs.edit().putInt("liberada",liberada).apply();
            limpar(); titulo=texto("Você escapou!",38,Color.YELLOW);
            info=texto("Fugiu da polícia em "+cidades[fase-1]+"! Pontos: "+pontos+". Viaturas destruídas: "+viaturas+".",24,Color.WHITE);
            falar(info.getText().toString());
            if(fase<10) botao("Próxima fase: "+cidades[fase],v->iniciar(fase+1));
            else botao("Jogar de novo",v->iniciar(1));
            botao("Menu",v->menu());
        } else if(policia<=0 || vida<=0){ jogando=false; pararLoop(); pararSons(); som(R.raw.prisao); vibrar(600);
            limpar(); titulo=texto("Preso!",38,Color.RED);
            info=texto((vida<=0?"Seu veículo quebrou e você foi preso. ":"A polícia te pegou em "+cidades[fase-1]+". Você foi preso! ")+"Pontos: "+pontos+".",24,Color.WHITE);
            final String msg=info.getText().toString(); handler.postDelayed(()->falar(msg),1800);
            botao("Tentar de novo",v->iniciar(fase));
            botao("Menu",v->menu());
        }
    }
    protected void onPause(){ super.onPause(); if(jogando) pausado=true; if(pool!=null) pool.autoPause(); }
    protected void onDestroy(){ pararLoop(); pararSons(); if(tts!=null){tts.stop();tts.shutdown();} super.onDestroy(); }
}
