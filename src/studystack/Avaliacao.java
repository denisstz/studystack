package studystack;

import java.util.UUID;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Objects;

public class Avaliacao {
    private final String id = UUID.randomUUID().toString();
    private String nome;
    private TipoAvaliacao tipo;
    private Date data;
    private Materia materia;

    public Avaliacao(String nome, TipoAvaliacao tipo, Date data) {
        this.nome = Objects.requireNonNull(nome, "nome não pode ser nulo");
        this.tipo = Objects.requireNonNull(tipo, "tipo não pode ser nulo");
        this.data = Objects.requireNonNull(data, "data não pode ser nula");
    }

    public void alterarData(Date data) {
        this.data = Objects.requireNonNull(data, "data não pode ser nula");
    }

    public void alterarTipo(TipoAvaliacao tipo) {
        this.tipo = Objects.requireNonNull(tipo, "tipo não pode ser nulo");
    }

    /** Chamado pela Materia ao adicionar/remover a avaliação. */
    void setMateria(Materia materia) {
        this.materia = materia;
    }

    public String getNome() { return nome; }
    public TipoAvaliacao getTipo() { return tipo; }
    public Date getData() { return new Date(data.getTime()); }
    public Materia getMateria() { return materia; }

    @Override
    public String toString() {
        return nome + " [" + tipo + ", " + new SimpleDateFormat("dd/MM/yyyy").format(data) + "]";
    }

    public String getId() { return id; }
}
