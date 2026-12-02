package com.example.peydey;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.net.InetAddresses;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.net.InetAddress;
import java.net.URI;
import java.util.List;

public class ApiClient {
    private static final String BASE_URL = BuildConfig.API_URL;
    private static final String PAUSAS = "/api/breaks";
    private static RequestQueue fila;
    private final ComponentActivity activity;
    private final ActivityResultLauncher<String> pedirPermissao;
    private Request<?> aguardandoPermissao;
    private Falha falhaPendente;

    public ApiClient(ComponentActivity activity) {
        this.activity = activity;
        synchronized (ApiClient.class) {
            if (fila == null) fila = Volley.newRequestQueue(activity.getApplicationContext());
        }
        pedirPermissao = activity.registerForActivityResult(new ActivityResultContracts.RequestPermission(), permitido -> {
            Request<?> request = aguardandoPermissao;
            Falha falha = falhaPendente;
            aguardandoPermissao = null;
            falhaPendente = null;
            if (request == null) return;
            if (permitido) fila.add(request);
            else falha.executar("Permita o acesso a dispositivos próximos nas permissões do PeyDey para usar a API local.");
        });
    }

    public interface Sucesso<T> {
        void executar(T resultado);
    }

    public interface Falha {
        void executar(String mensagem);
    }

    public void login(String email, String senha, Sucesso<AppUser> sucesso, Falha falha) {
        try {
            enviarObjeto(Request.Method.POST, "/api/login", UserDao.login(email, senha),
                    AppUser::new, sucesso, falha);
        } catch (JSONException erro) {
            falha.executar("Dados de login inválidos.");
        }
    }

    public void criarUsuario(String nome, String email, String senha, String salario, String horas,
                             Sucesso<AppUser> sucesso, Falha falha) {
        try {
            JSONObject corpo = UserDao.cadastro(nome, email, senha, salario, horas);
            enviarObjeto(Request.Method.POST, "/api/users", corpo, AppUser::new, sucesso, falha);
        } catch (JSONException | NumberFormatException erro) {
            falha.executar("Confira os dados do cadastro, incluindo salário e horas.");
        }
    }

    public void listarPausas(long userId, Sucesso<List<BreakEntry>> sucesso, Falha falha) {
        JsonArrayRequest request = new JsonArrayRequest(Request.Method.GET, BASE_URL + PAUSAS + "?userId=" + userId,
                null, resposta -> {
                    try {
                        sucesso.executar(HistoryRepository.converterLista(resposta));
                    } catch (JSONException erro) {
                        falha.executar("Resposta de pausas inválida.");
                    }
                }, erro -> falha.executar(mensagemErro(erro)));
        enfileirar(request, falha);
    }

    public void criarPausa(long userId, String categoria, String inicio, int segundos,
                           Sucesso<BreakEntry> sucesso, Falha falha) {
        try {
            JSONObject corpo = HistoryRepository.novaPausa(userId, categoria, inicio, segundos);
            enviarObjeto(Request.Method.POST, PAUSAS, corpo, HistoryRepository::converterPausa, sucesso, falha);
        } catch (JSONException erro) {
            falha.executar("Dados de pausa inválidos.");
        }
    }

    public void atualizarPausa(BreakEntry original, String categoria, String inicio, int segundos,
                               Sucesso<BreakEntry> sucesso, Falha falha) {
        try {
            JSONObject corpo = HistoryRepository.alteracoes(original, categoria, inicio, segundos);
            enviarObjeto(Request.Method.PUT, PAUSAS + "/" + original.getId(), corpo,
                    HistoryRepository::converterPausa, sucesso, falha);
        } catch (JSONException erro) {
            falha.executar("Dados de pausa inválidos.");
        }
    }

    public void excluirPausa(long id, Sucesso<Void> sucesso, Falha falha) {
        StringRequest request = new StringRequest(Request.Method.DELETE, BASE_URL + PAUSAS + "/" + id,
                resposta -> sucesso.executar(null), erro -> falha.executar(mensagemErro(erro)));
        enfileirar(request, falha);
    }

    private interface Conversor<T> {
        T converter(JSONObject json) throws JSONException;
    }

    private <T> void enviarObjeto(int metodo, String path, JSONObject corpo, Conversor<T> conversor,
                                  Sucesso<T> sucesso, Falha falha) {
        JsonObjectRequest request = new JsonObjectRequest(metodo, BASE_URL + path, corpo, resposta -> {
            try {
                sucesso.executar(conversor.converter(resposta));
            } catch (JSONException erro) {
                falha.executar("Resposta da API inválida.");
            }
        }, erro -> falha.executar(mensagemErro(erro)));
        enfileirar(request, falha);
    }

    private void enfileirar(Request<?> request, Falha falha) {
        request.setTag(this);
        request.setShouldCache(false);
        request.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        if (Build.VERSION.SDK_INT >= 37 && usaRedeLocal()
                && activity.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            if (aguardandoPermissao == null) {
                aguardandoPermissao = request;
                falhaPendente = falha;
                pedirPermissao.launch(Manifest.permission.ACCESS_LOCAL_NETWORK);
            } else {
                falha.executar("Aguarde a autorização para acessar a API local.");
            }
            return;
        }
        fila.add(request);
    }

    @androidx.annotation.RequiresApi(37)
    private boolean usaRedeLocal() {
        String host = URI.create(BASE_URL).getHost();
        if (host == null || host.equalsIgnoreCase("localhost")) return false;
        if (!InetAddresses.isNumericAddress(host)) return host.endsWith(".local") || !host.contains(".");
        InetAddress endereco = InetAddresses.parseNumericAddress(host);
        return endereco.isSiteLocalAddress() || endereco.isLinkLocalAddress()
                || (endereco.getAddress().length == 16 && (endereco.getAddress()[0] & 0xfe) == 0xfc);
    }

    public void cancelarPendentes() {
        aguardandoPermissao = null;
        falhaPendente = null;
        fila.cancelAll(this);
    }

    private String mensagemErro(VolleyError erro) {
        if (erro.networkResponse == null) return "Falha de conexão com a API.";
        String mensagem = "Erro HTTP " + erro.networkResponse.statusCode;
        if (erro.networkResponse.data == null) return mensagem;
        try {
            String corpo = new String(erro.networkResponse.data, StandardCharsets.UTF_8);
            return new JSONObject(corpo).optString("erro", mensagem);
        } catch (JSONException ignorado) {
            return mensagem;
        }
    }
}
