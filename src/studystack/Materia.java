package studystack;

import java.util.UUID;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Materia {
    private final String id = UUID.randomUUID().toString();
    private String nome;
    private List<Tarefa> tarefas;
    private List<Avaliacao> avaliacoes;

    public Materia(String nome) {
        this.nome = Objects.requireNonNull(nome, "nome não pode ser nulo");
        this.tarefas = new ArrayList<>();
        this.avaliacoes = new ArrayList<>();
    }

    public void adicionarTarefa(Tarefa tarefa) {
        tarefas.add(Objects.requireNonNull(tarefa, "tarefa não pode ser nula"));
    }

    public void removerTarefa(Tarefa tarefa) {
        tarefas.remove(tarefa);
    }

    public List<Tarefa> listarTarefas() {
        return Collections.unmodifiableList(new ArrayList<>(tarefas));
    }

    public void adicionarAvaliacao(Avaliacao avaliacao) {
        Objects.requireNonNull(avaliacao, "avaliacao não pode ser nula");
        if (avaliacao.getMateria() != null && avaliacao.getMateria() != this) {
            throw new IllegalArgumentException("A avaliação já pertence a outra matéria");
        }
        if (!avaliacoes.contains(avaliacao)) {
            avaliacoes.add(avaliacao);
            avaliacao.setMateria(this);
        }
    }

    public void removerAvaliacao(Avaliacao avaliacao) {
        if (avaliacoes.remove(avaliacao)) {
            avaliacao.setMateria(null);
        }
    }

    public List<Avaliacao> listarAvaliacoes() {
        return Collections.unmodifiableList(new ArrayList<>(avaliacoes));
    }

    public String getNome() { return nome; }

    @Override
    public String toString() {
        return nome;
    }

    public String getId() { return id; }
}
