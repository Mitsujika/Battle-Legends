package battlelegends;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.*;

public class HistoriaCheck {
    private static final File OUT = new File("build/test-results/historia");
    private static final String[] TEXTOS = {
        "«Me arrebataron todo aquella noche.»",
        "Desde entonces, solo vivo para encontrar respuestas.",
        "Armero luchaba por poder, no por justicia.",
        "Netrunner conocía los secretos de nuestros enemigos.",
        "KarMa entró en nuestras mentes y cambió nuestro destino."
    };
    private static final String[] ARCHIVOS = {
        "01-aquella-noche.png", "02-respuestas.png", "03-armero.png", "04-netrunner.png", "05-karma.png"
    };
    public static void main(String[] args) throws Exception {
        java.nio.file.Files.createDirectories(OUT.toPath());
        SwingUtilities.invokeAndWait(() -> {
            try {
                comprobar();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }
    private static void comprobar() throws Exception {
        Escenario[] escenas = CatalogoEscenarios.crearHistoria();
        exigir(escenas.length == 5, "Deben existir exactamente cinco viñetas");
        for (int i=0; i<5; i++) {
            exigir(TEXTOS[i].equals(escenas[i].getNombre()), "Orden/texto " + i);
            BufferedImage carga = escenas[i].cargarImagen();
            exigir(carga != null && carga.getWidth()==1600 && carga.getHeight()==900, "Carga " + i);
            BufferedImage esperada = ImageIO.read(Path.of("src/battlelegends/historia", ARCHIVOS[i]).toFile());
            int[] actual = carga.getRGB(0,0,1600,900,null,0,1600);
            int[] original = esperada.getRGB(0,0,1600,900,null,0,1600);
            exigir(java.util.Arrays.equals(actual,original), "Recurso correcto " + i);
        }
        AtomicInteger completada = new AtomicInteger();
        AtomicInteger cancelada = new AtomicInteger();
        PanelHistoria panel = new PanelHistoria(escenas, completada::incrementAndGet, cancelada::incrementAndGet);
        JButton anterior=boton(panel,"Anterior"), menu=boton(panel,"Volver al menú");
        exigir(panel.getIndiceActual()==0 && !anterior.isEnabled(), "Inicio en primera");
        anterior.doClick(0);
        exigir(panel.getIndiceActual()==0, "No se retrocede antes del inicio");
        for (int i=0;i<5;i++) {
            exigir(panel.getIndiceActual()==i, "Avance en orden " + i);
            Component lienzo = componente(panel,"vinetaHistoria");
            exigir(TEXTOS[i].equals(lienzo.getAccessibleContext().getAccessibleName()), "Imagen accesible correcta " + i);
            render(panel,1200,775,"historia-"+(i+1)+"-1200.png");
            render(panel,800,500,"historia-"+(i+1)+"-800.png");
            render(panel,480,320,"historia-"+(i+1)+"-480.png");
            if (i<4) {
                exigir("Siguiente".equals(panel.getBotonSiguiente().getText()), "Texto siguiente");
                panel.getBotonSiguiente().doClick(0);
            }
        }
        exigir("Finalizar".equals(panel.getBotonSiguiente().getText()), "Finalizar solo al final");
        exigir(completada.get()==0 && cancelada.get()==0, "No cierre prematuro");
        anterior.doClick(0);
        exigir(panel.getIndiceActual()==3 && "Siguiente".equals(panel.getBotonSiguiente().getText()), "Retroceso desde última");
        panel.getBotonSiguiente().doClick(0);
        exigir(panel.getIndiceActual()==4, "Regreso a última");
        panel.getBotonSiguiente().doClick(0);
        exigir(completada.get()==1 && panel.isFinalizada() && cancelada.get()==0, "Finalización única");
        panel.siguiente(); panel.anterior(); panel.volverAlMenu();
        exigir(completada.get()==1 && cancelada.get()==0 && panel.getIndiceActual()==4, "Cierre idempotente");

        PanelHistoria cancelable = new PanelHistoria(escenas, completada::incrementAndGet, cancelada::incrementAndGet);
        cancelable.getBotonSiguiente().doClick(0);
        boton(cancelable,"Volver al menú").doClick(0);
        cancelable.siguiente(); cancelable.volverAlMenu();
        exigir(cancelada.get()==1 && completada.get()==1 && !cancelable.isFinalizada() && cancelable.getIndiceActual()==1, "Volver al menú cancela sin finalizar");

        PanelHistoria reinicio = new PanelHistoria(escenas, completada::incrementAndGet, cancelada::incrementAndGet);
        exigir(reinicio.getIndiceActual()==0 && !boton(reinicio,"Anterior").isEnabled(), "Reinicio desde primera");
        tecla(reinicio,"RIGHT"); exigir(reinicio.getIndiceActual()==1, "Flecha derecha");
        tecla(reinicio,"LEFT"); exigir(reinicio.getIndiceActual()==0, "Flecha izquierda");
        tecla(reinicio,"ESCAPE"); exigir(cancelada.get()==2 && !reinicio.isFinalizada(), "Escape cancela");
        System.out.println("HISTORIA OK: 5 viñetas exactas; recursos 1600x900 íntegros; 15 renders sin controles superpuestos; Anterior/Siguiente/Finalizar/menú/flechas/Escape/reinicio/cierre único.");
    }
    private static void tecla(PanelHistoria panel,String nombre) {
        Object accion=panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(nombre));
        exigir(accion!=null,"Tecla registrada " + nombre);
        panel.getActionMap().get(accion).actionPerformed(new ActionEvent(panel,ActionEvent.ACTION_PERFORMED,nombre));
    }
    private static void render(PanelHistoria panel,int ancho,int alto,String archivo) throws Exception {
        panel.setSize(ancho,alto);
        disponer(panel);
        Component lienzo=componente(panel,"vinetaHistoria");
        Rectangle area=SwingUtilities.convertRectangle(lienzo.getParent(),lienzo.getBounds(),panel);
        exigir(area.width>0 && area.height>0,"Área de imagen válida");
        Rectangle todo=new Rectangle(0,0,ancho,alto);
        for (JButton b:botones(panel)) {
            Rectangle limites=SwingUtilities.convertRectangle(b.getParent(),b.getBounds(),panel);
            exigir(todo.contains(limites),"Control completamente visible " + b.getText()+" @"+ancho+"x"+alto+" "+limites);
            exigir(!limites.intersects(area),"Control fuera de ilustración");
        }
        BufferedImage salida=new BufferedImage(ancho,alto,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=salida.createGraphics();
        panel.printAll(g);g.dispose();
        ImageIO.write(salida,"png",new File(OUT,archivo));
    }
    private static void disponer(Container p) {p.doLayout();for(Component c:p.getComponents()) if(c instanceof Container hijo) disponer(hijo);}
    private static Component componente(Container p,String nombre) {
        for(Component c:p.getComponents()) {
            if(nombre.equals(c.getName())) return c;
            if(c instanceof Container hijo) {Component r=componente(hijo,nombre);if(r!=null)return r;}
        }
        return null;
    }
    private static List<JButton> botones(Container p) {
        List<JButton> r=new ArrayList<>();
        for(Component c:p.getComponents()) {if(c instanceof JButton b)r.add(b);if(c instanceof Container hijo)r.addAll(botones(hijo));}
        return r;
    }
    private static JButton boton(Container p,String texto) {return botones(p).stream().filter(b->texto.equals(b.getText())).findFirst().orElseThrow();}
    private static void exigir(boolean ok,String detalle){if(!ok)throw new AssertionError(detalle);}
}
