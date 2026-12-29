package lk.timbertrack.felling.fr17_log_tags.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.error.NotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-17: the printable tag of one log (a 7 x 10 cm label with its QR code). */
@Service
public class LogTagsExtrasService {

    private final JdbcTemplate jdbc;

    public LogTagsExtrasService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public byte[] label(Long id) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT l.log_no, COALESCE(l.qr_code, l.log_no) AS qr, l.length_m, l.volume_m3, l.grade, sp.common_name AS species,
                       t.tag_no
                  FROM felling.logs l
                  JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                  LEFT JOIN site.trees t ON t.id = ft.tree_id
                  LEFT JOIN admin.species sp ON sp.id = COALESCE(l.species_id, ft.species_id)
                 WHERE l.id = ?
                """, id);
        if (rows.isEmpty()) {
            throw new NotFoundException("felling.logs", id);
        }
        Map<String, Object> log = rows.get(0);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(new Rectangle(198, 283), 12, 12, 12, 12);
        PdfWriter.getInstance(pdf, out);
        pdf.open();
        Paragraph number = new Paragraph(String.valueOf(log.get("log_no")), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14));
        number.setAlignment(Element.ALIGN_CENTER);
        pdf.add(number);
        Image qr = qrCode(String.valueOf(log.get("qr")));
        qr.scaleToFit(150, 150);
        qr.setAlignment(Element.ALIGN_CENTER);
        pdf.add(qr);
        for (String line : new String[] {"Species: " + text(log.get("species")), "Tree: " + text(log.get("tag_no")),
                "Length: " + text(log.get("length_m")) + " m", "Volume: " + text(log.get("volume_m3")) + " m3",
                "Grade: " + text(log.get("grade"))}) {
            pdf.add(new Paragraph(line, FontFactory.getFont(FontFactory.HELVETICA, 9)));
        }
        pdf.close();
        return out.toByteArray();
    }

    private static Image qrCode(String content) {
        try {
            BitMatrix bits = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 300, 300);
            BufferedImage picture = new BufferedImage(bits.getWidth(), bits.getHeight(), BufferedImage.TYPE_BYTE_BINARY);
            for (int x = 0; x < bits.getWidth(); x++) {
                for (int y = 0; y < bits.getHeight(); y++) {
                    picture.setRGB(x, y, bits.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }
            return Image.getInstance(picture, null);
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("The QR code could not be made", e);
        }
    }

    private static String text(Object value) {
        return value == null ? "-" : value.toString();
    }
}
