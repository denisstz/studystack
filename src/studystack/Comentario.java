package studystack;

import java.util.UUID;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

public class Comentario {
    private final String id = UUID.randomUUID().toString();
    private String texto;
    private Date data;
    private List<Anexo> anexos;

    public Comentario(String texto) {
        this.texto = Objects.requireNonNull(texto, "texto não pode ser nulo");
        this.data = new Date();
        this.anexos = new ArrayList<>();
    }

    public void editarTexto(String texto) {
        this.texto = Objects.requireNonNull(texto, "texto não pode ser nulo");
    }

    public void adicionarAnexo(Path arquivo) {
        Objects.requireNonNull(arquivo, "arquivo não pode ser nulo");
        if (!Files.isRegularFile(arquivo)) {
            throw new IllegalArgumentException("Arquivo não encontrado: " + arquivo);
        }
        try {
            String nome = arquivo.getFileName().toString();
            long tamanho = Files.size(arquivo);
            Anexo anexo = new Anexo(nome, Anexo.detectarTipo(nome), tamanho,
                    arquivo.toAbsolutePath().toString());
            anexos.add(anexo);
        } catch (IOException e) {
            throw new UncheckedIOException("Erro ao ler o arquivo: " + arquivo, e);
        }
    }

    public void removerAnexo(Anexo anexo) {
        anexos.remove(anexo);
    }

    public List<Anexo> listarAnexos() {
        return Collections.unmodifiableList(new ArrayList<>(anexos));
    }

    public String getTexto() { return texto; }
    public Date getData() { return new Date(data.getTime()); }

    @Override
    public String toString() {
        return texto + " [" + anexos.size() + " anexo(s)]";
    }

    public String getId() { return id; }
}
