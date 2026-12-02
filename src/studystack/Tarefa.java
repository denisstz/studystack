package studystack;

import java.util.UUID;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Tarefa {
    private final String id = UUID.randomUUID().toString();
    private String nome;
    private Status status;
    private Prioridade prioridade;
    private List<Comentario> comentarios;

    public Tarefa(String nome) {
        this(nome, Prioridade.MEDIA);
    }

    public Tarefa(String nome, Prioridade prioridade) {
        this.nome = Objects.requireNonNull(nome, "nome não pode ser nulo");
        this.prioridade = Objects.requireNonNull(prioridade, "prioridade não pode ser nula");
        this.status = Status.NAO_INICIADO;
        this.comentarios = new ArrayList<>();
    }

    public void mudarStatus(Status status) {
        this.status = Objects.requireNonNull(status, "status não pode ser nulo");
    }

    public void mudarPrioridade(Prioridade prioridade) {
        this.prioridade = Objects.requireNonNull(prioridade, "prioridade não pode ser nula");
    }

    public void adicionarComentario(Comentario comentario) {
        comentarios.add(Objects.requireNonNull(comentario, "comentario não pode ser nulo"));
    }

    public void removerComentario(Comentario comentario) {
        comentarios.remove(comentario);
    }

    public List<Comentario> listarComentarios() {
        return Collections.unmodifiableList(new ArrayList<>(comentarios));
    }

    public String getNome() { return nome; }
    public Status getStatus() { return status; }
    public Prioridade getPrioridade() { return prioridade; }

    @Override
    public String toString() {
        return nome + " [" + status + ", " + prioridade + "]";
    }

    public String getId() { return id; }
}
