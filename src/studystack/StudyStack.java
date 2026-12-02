package studystack;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class StudyStack {
    private final List<Materia> materias;
    private final List<Coluna> colunas;
    private Visualizacao visualizacaoAtual;

    public StudyStack() {
        this.materias = new ArrayList<>();
        this.colunas = new ArrayList<>();
        for (Status s : Status.values()) {
            this.colunas.add(new Coluna(s, this));
        }
        this.visualizacaoAtual = Visualizacao.POR_MATERIA;
    }

    public void adicionarMateria(Materia materia) {
        Objects.requireNonNull(materia, "materia não pode ser nula");
        if (!materias.contains(materia)) {
            materias.add(materia);
        }
    }

    public void removerMateria(Materia materia) {
        materias.remove(materia);
    }

    public void moverTarefa(Tarefa tarefa, Status novoStatus) {
        Objects.requireNonNull(tarefa, "tarefa não pode ser nula");
        Objects.requireNonNull(novoStatus, "novoStatus não pode ser nulo");
        boolean encontrada = materias.stream().anyMatch(m -> m.listarTarefas().contains(tarefa));
        if (!encontrada) {
            throw new IllegalArgumentException("A tarefa não pertence a nenhuma matéria do StudyStack");
        }
        tarefa.mudarStatus(novoStatus);
    }

    public List<Tarefa> listarTarefasPorStatus(Status status) {
        return materias.stream()
                .flatMap(m -> m.listarTarefas().stream())
                .filter(t -> t.getStatus() == status)
                .collect(Collectors.toList());
    }

    public void mudarVisualizacao(Visualizacao visualizacao) {
        this.visualizacaoAtual = Objects.requireNonNull(visualizacao, "visualizacao não pode ser nula");
    }

    public List<Avaliacao> listarAvaliacoes() {
        return materias.stream()
                .flatMap(m -> m.listarAvaliacoes().stream())
                .collect(Collectors.toList());
    }

    public Map<Materia, List<Avaliacao>> listarAvaliacoesPorMateria() {
        Map<Materia, List<Avaliacao>> mapa = new LinkedHashMap<>();
        for (Materia m : materias) {
            mapa.put(m, m.listarAvaliacoes());
        }
        return mapa;
    }

    public List<Avaliacao> listarAvaliacoesPorData(Date data) {
        Objects.requireNonNull(data, "data não pode ser nula");
        LocalDate alvo = paraLocalDate(data);
        return listarAvaliacoes().stream()
                .filter(a -> paraLocalDate(a.getData()).equals(alvo))
                .collect(Collectors.toList());
    }

    public List<Avaliacao> ordenarAvaliacoesPorData() {
        List<Avaliacao> lista = listarAvaliacoes();
        lista.sort(Comparator.comparing(Avaliacao::getData));
        return lista;
    }

    public List<Avaliacao> filtrarAvaliacoesPorTipo(TipoAvaliacao tipo) {
        return listarAvaliacoes().stream()
                .filter(a -> a.getTipo() == tipo)
                .collect(Collectors.toList());
    }

    public List<Avaliacao> buscarAvaliacao(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String busca = texto.trim().toLowerCase(Locale.ROOT);
        return listarAvaliacoes().stream()
                .filter(a -> a.getNome().toLowerCase(Locale.ROOT).contains(busca)
                        || (a.getMateria() != null
                            && a.getMateria().getNome().toLowerCase(Locale.ROOT).contains(busca)))
                .collect(Collectors.toList());
    }

    private static LocalDate paraLocalDate(Date d) {
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public List<Materia> getMaterias() { return Collections.unmodifiableList(new ArrayList<>(materias)); }
    public List<Coluna> getColunas() { return Collections.unmodifiableList(colunas); }
    public Visualizacao getVisualizacaoAtual() { return visualizacaoAtual; }
}
