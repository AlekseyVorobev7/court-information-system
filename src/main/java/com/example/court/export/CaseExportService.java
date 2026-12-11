package com.example.court.export;

import com.example.court.model.*;
import org.springframework.stereotype.Service;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

@Service
public class CaseExportService {
    private static String safe(String value) { return value == null ? "" : value; }
    private static String xml(String value) { return safe(value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }
    public byte[] docx(CourtCase c, List<Hearing> hearings, List<CasePhoto> photos) throws IOException {
        StringBuilder body = new StringBuilder();
        paragraph(body, "Дело № " + safe(c.getCaseNumber()), true);
        paragraph(body, c.getTitle(), true);
        paragraph(body, "Категория: " + safe(c.getCategory()), false);
        paragraph(body, "Статус: " + safe(c.getStatus()), false);
        paragraph(body, "Судья: " + safe(c.getJudge()), false);
        paragraph(body, "Дата поступления: " + (c.getReceivedAt() == null ? "" : c.getReceivedAt()), false);
        paragraph(body, "Описание: " + safe(c.getDescription()), false);
        paragraph(body, "Заседания и стенограммы", true);
        for (Hearing h : hearings) {
            paragraph(body, "Заседание: " + h.getStartsAt() + ", зал: " + safe(h.getRoom()), true);
            paragraph(body, "Результат: " + safe(h.getResult()), false);
            paragraph(body, "Стенограмма: " + safe(h.getTranscript()), false);
        }
        paragraph(body, "Фотографии", true);
        for (CasePhoto p : photos) paragraph(body, safe(p.getFileName()) + " — " + safe(p.getDescription()), false);
        String document = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>" + body + "<w:sectPr/></w:body></w:document>";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            entry(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>");
            entry(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
            entry(zip, "word/document.xml", document);
        }
        return out.toByteArray();
    }
    public byte[] archive(CourtCase c, List<Hearing> hearings, List<CasePhoto> photos) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            binaryEntry(zip, "case.pdf", pdf(c, hearings, photos));
            binaryEntry(zip, "case.docx", docx(c, hearings, photos));
            for (CasePhoto photo : photos) {
                String extension = switch (photo.getContentType()) {
                    case "image/png" -> ".png";
                    case "image/gif" -> ".gif";
                    case "image/webp" -> ".webp";
                    default -> ".jpg";
                };
                binaryEntry(zip, "photos/photo-" + photo.getId() + extension, photo.getContent());
            }
        }
        return out.toByteArray();
    }
    private void binaryEntry(ZipOutputStream zip, String name, byte[] content) throws IOException {
        zip.putNextEntry(new ZipEntry(name)); zip.write(content); zip.closeEntry();
    }
    private void paragraph(StringBuilder b, String value, boolean bold) {
        b.append("<w:p><w:r>"); if (bold) b.append("<w:rPr><w:b/></w:rPr>");
        b.append("<w:t xml:space=\"preserve\">").append(xml(value)).append("</w:t></w:r></w:p>");
    }
    private void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name)); zip.write(content.getBytes(StandardCharsets.UTF_8)); zip.closeEntry();
    }
    public byte[] pdf(CourtCase c, List<Hearing> hearings, List<CasePhoto> photos) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("Дело № " + safe(c.getCaseNumber())); lines.add(c.getTitle()); lines.add("");
        lines.add("Категория: " + safe(c.getCategory())); lines.add("Статус: " + safe(c.getStatus()));
        lines.add("Судья: " + safe(c.getJudge())); lines.add("Дата поступления: " + (c.getReceivedAt() == null ? "" : c.getReceivedAt()));
        lines.add("Описание: " + safe(c.getDescription())); lines.add(""); lines.add("Заседания и стенограммы");
        for (Hearing h : hearings) { lines.add("Заседание: " + h.getStartsAt() + ", зал: " + safe(h.getRoom())); lines.add("Результат: " + safe(h.getResult())); lines.add("Стенограмма: " + safe(h.getTranscript())); lines.add(""); }
        lines.add("Фотографии"); for (CasePhoto p : photos) lines.add(safe(p.getFileName()) + " — " + safe(p.getDescription()));
        List<byte[]> pages = new ArrayList<>();
        BufferedImage page = canvas(); Graphics2D g = graphics(page); int y = 90;
        Font font = new Font("SansSerif", Font.PLAIN, 24);
        for (String line : lines) {
            for (String part : wrap(g, line, font, 1100)) {
                if (y > 1650) { pages.add(jpeg(page)); page = canvas(); g = graphics(page); y = 90; }
                g.setFont(font); g.drawString(part, 70, y); y += 38;
            }
        }
        pages.add(jpeg(page)); return pdfPages(pages);
    }
    private BufferedImage canvas() { BufferedImage image = new BufferedImage(1240, 1754, BufferedImage.TYPE_INT_RGB); Graphics2D g = image.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0,0,1240,1754); g.dispose(); return image; }
    private Graphics2D graphics(BufferedImage image) { Graphics2D g=image.createGraphics(); g.setColor(Color.BLACK); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON); return g; }
    private List<String> wrap(Graphics2D g,String text,Font font,int width) {
        g.setFont(font); List<String> out=new ArrayList<>(); StringBuilder row=new StringBuilder();
        for (String word : text.split("\\s+")) { String next=row.isEmpty()?word:row+" "+word; if(g.getFontMetrics().stringWidth(next)>width && !row.isEmpty()){out.add(row.toString());row=new StringBuilder(word);}else row=new StringBuilder(next); }
        out.add(row.toString()); return out;
    }
    private byte[] jpeg(BufferedImage image) throws IOException { ByteArrayOutputStream out=new ByteArrayOutputStream();ImageIO.write(image,"jpg",out);return out.toByteArray(); }
    private byte[] pdfPages(List<byte[]> pages) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream(); List<Integer> offsets=new ArrayList<>(); offsets.add(0);
        out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
        int count=2+pages.size()*3;
        for(int id=1;id<=count;id++){
            offsets.add(out.size());out.write((id+" 0 obj\n").getBytes(StandardCharsets.US_ASCII));
            if(id==1) out.write("<< /Type /Catalog /Pages 2 0 R >>\n".getBytes(StandardCharsets.US_ASCII));
            else if(id==2){StringBuilder kids=new StringBuilder();for(int i=0;i<pages.size();i++)kids.append(3+i*3).append(" 0 R ");out.write(("<< /Type /Pages /Kids ["+kids+"] /Count "+pages.size()+" >>\n").getBytes(StandardCharsets.US_ASCII));}
            else {int index=(id-3)/3,part=(id-3)%3,base=3+index*3;
                if(part==0) out.write(("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /XObject << /Im0 "+(base+1)+" 0 R >> >> /Contents "+(base+2)+" 0 R >>\n").getBytes(StandardCharsets.US_ASCII));
                else if(part==1){byte[] data=pages.get(index);out.write(("<< /Type /XObject /Subtype /Image /Width 1240 /Height 1754 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "+data.length+" >>\nstream\n").getBytes(StandardCharsets.US_ASCII));out.write(data);out.write("\nendstream\n".getBytes(StandardCharsets.US_ASCII));}
                else {byte[] data="q 595 0 0 842 0 0 cm /Im0 Do Q\n".getBytes(StandardCharsets.US_ASCII);out.write(("<< /Length "+data.length+" >>\nstream\n").getBytes(StandardCharsets.US_ASCII));out.write(data);out.write("endstream\n".getBytes(StandardCharsets.US_ASCII));}
            }
            out.write("endobj\n".getBytes(StandardCharsets.US_ASCII));
        }
        int xref=out.size();out.write(("xref\n0 "+(count+1)+"\n0000000000 65535 f \n").getBytes(StandardCharsets.US_ASCII));
        for(int id=1;id<=count;id++)out.write(String.format(Locale.ROOT,"%010d 00000 n \n",offsets.get(id)).getBytes(StandardCharsets.US_ASCII));
        out.write(("trailer\n<< /Size "+(count+1)+" /Root 1 0 R >>\nstartxref\n"+xref+"\n%%EOF").getBytes(StandardCharsets.US_ASCII));
        return out.toByteArray();
    }
}
