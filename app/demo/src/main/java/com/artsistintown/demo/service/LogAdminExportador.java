package com.artsistintown.demo.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import com.artsistintown.demo.dto.LogAdminResponse;

/**
 * Exporta los logs de administracion a CSV y a PDF.
 */
@Component
public class LogAdminExportador {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private static final Color CABECERA = new Color(40, 40, 52);
    private static final Color FILA_PAR = new Color(244, 244, 247);
    private static final Color BORDE = new Color(210, 210, 218);

    // ---- CSV ----

    /**
     * CSV separado por ';' y con BOM UTF-8: es lo que Excel en espanyol abre directamente,
     * con las tildes bien y cada campo en su columna.
     */
    public byte[] csv(List<LogAdminResponse> logs) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        fila(sb, "Fecha", "Administrador", "ID administrador", "Acción", "ID afectado", "Detalle");
        for (LogAdminResponse l : logs) {
            fila(sb, l.fecha().format(FECHA), l.nombreAdmin(), String.valueOf(l.adminId()),
                    l.accion().getEtiqueta(), l.entidadId() == null ? "" : String.valueOf(l.entidadId()),
                    l.detalle());
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void fila(StringBuilder sb, String... campos) {
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(campo(campos[i]));
        }
        sb.append("\r\n");
    }

    static String campo(String valor) {
        String v = valor == null ? "" : valor;
        // Los nombres los escribe cualquier usuario al registrarse: un valor que empieza por
        // = + - @ lo ejecutaria Excel como formula. Con una comilla delante se muestra como texto.
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    // ---- PDF ----

    /**
     * Tabla en A4 apaisado. filtros describe lo que se ha exportado (o null si es todo).
     */
    public byte[] pdf(List<LogAdminResponse> logs, String filtros) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        PdfWriter.getInstance(doc, salida);
        doc.addTitle("Registro de actividad de administración");
        doc.addCreator("ArtistInTown");
        doc.open();

        doc.add(new Paragraph("Registro de actividad de administración", new Font(Font.HELVETICA, 16, Font.BOLD)));
        Font gris = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.GRAY);
        doc.add(new Paragraph("ArtistInTown · generado el " + LocalDateTime.now().format(FECHA)
                + " · " + (logs.size() == 1 ? "1 registro" : logs.size() + " registros"), gris));
        if (filtros != null) {
            doc.add(new Paragraph("Filtros: " + texto(filtros), gris));
        }

        PdfPTable tabla = new PdfPTable(new float[] { 2.1f, 2.2f, 1.8f, 6.5f });
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(12);
        tabla.setHeaderRows(1);

        Font fuenteCabecera = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
        for (String titulo : List.of("Fecha", "Administrador", "Acción", "Detalle")) {
            PdfPCell celda = celda(titulo, fuenteCabecera);
            celda.setBackgroundColor(CABECERA);
            tabla.addCell(celda);
        }

        Font fuente = new Font(Font.HELVETICA, 8.5f);
        if (logs.isEmpty()) {
            PdfPCell vacia = celda("No hay actividad que coincida con el filtro.", fuente);
            vacia.setColspan(4);
            vacia.setHorizontalAlignment(Element.ALIGN_CENTER);
            tabla.addCell(vacia);
        }
        for (int i = 0; i < logs.size(); i++) {
            LogAdminResponse l = logs.get(i);
            Color fondo = i % 2 == 1 ? FILA_PAR : Color.WHITE;
            for (String valor : List.of(l.fecha().format(FECHA), l.nombreAdmin() + " (#" + l.adminId() + ")",
                    l.accion().getEtiqueta(), l.detalle())) {
                PdfPCell celda = celda(valor, fuente);
                celda.setBackgroundColor(fondo);
                tabla.addCell(celda);
            }
        }

        doc.add(tabla);
        doc.close();
        return salida.toByteArray();
    }

    private static PdfPCell celda(String valor, Font fuente) {
        PdfPCell celda = new PdfPCell(new Phrase(texto(valor), fuente));
        celda.setPadding(5);
        celda.setBorder(Rectangle.BOX);
        celda.setBorderColor(BORDE);
        return celda;
    }

    // Las fuentes estandar del PDF (Helvetica, codificacion Windows-1252) no tienen la flecha
    // de los detalles de edicion; las tildes, la ñ, el · y el € si estan.
    private static String texto(String valor) {
        return valor.replace("→", "->");
    }
}
