package studystack;

import java.util.List;
import java.util.Objects;

public class Coluna {
    private Status status;
    private final StudyStack quadro;

    Coluna(Status status, StudyStack quadro) {
        this.status = Objects.requireNonNull(status, "status não pode ser nulo");
        this.quadro = Objects.requireNonNull(quadro, "quadro não pode ser nulo");
    }

    public List<Tarefa> listarTarefas() {
        return quadro.listarTarefasPorStatus(status);
    }

    public Status getStatus() { return status; }

    @Override
    public String toString() {
        return status.toString();
    }
}
