package studystack;

import java.util.UUID;

import java.util.Date;
import java.util.Objects;

public class Anexo {
    private final String id = UUID.randomUUID().toString();
    private String nomeArquivo;
    private TipoAnexo tipo;
    private long tamanhoBytes;
    private String caminho;
    private Date dataUpload;

    public Anexo(String nomeArquivo, TipoAnexo tipo, long tamanhoBytes, String caminho) {
        this.nomeArquivo = Objects.requireNonNull(nomeArquivo, "nomeArquivo não pode ser nulo");
        this.tipo = Objects.requireNonNull(tipo, "tipo não pode ser nulo");
        if (tamanhoBytes < 0) {
            throw new IllegalArgumentException("tamanhoBytes não pode ser negativo");
        }
        this.tamanhoBytes = tamanhoBytes;
        this.caminho = Objects.requireNonNull(caminho, "caminho não pode ser nulo");
        this.dataUpload = new Date();
    }

    /** Deduz o tipo do anexo a partir da extensão do arquivo. */
    public static TipoAnexo detectarTipo(String nomeArquivo) {
        String nome = nomeArquivo.toLowerCase();
        if (nome.endsWith(".pdf")) {
            return TipoAnexo.PDF;
        }
        if (nome.endsWith(".png") || nome.endsWith(".jpg") || nome.endsWith(".jpeg")
                || nome.endsWith(".gif") || nome.endsWith(".bmp") || nome.endsWith(".webp")) {
            return TipoAnexo.IMAGEM;
        }
        return TipoAnexo.ARQUIVO;
    }

    public String getNomeArquivo() { return nomeArquivo; }
    public TipoAnexo getTipo() { return tipo; }
    public long getTamanhoBytes() { return tamanhoBytes; }
    public String getCaminho() { return caminho; }
    public Date getDataUpload() { return new Date(dataUpload.getTime()); }

    @Override
    public String toString() {
        return nomeArquivo + " (" + tipo + ", " + tamanhoBytes + " bytes)";
    }

    public String getId() { return id; }
}
