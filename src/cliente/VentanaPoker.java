package cliente;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JSlider;

import modelo.EstadoMesa;

//esta es la ventana del juego: arriba la mesa y abajo los botones de las acciones
//los botones solo se ativan cuando se pueden usar
public class VentanaPoker extends JFrame {
	
	private final Panel_de_la_mesa mesa = new Panel_de_la_mesa();
	private final JButton bEmpezar = crearBoton("Empezar mano", new Color(45, 120, 200));
	private final JButton bPasar = crearBoton("Pasar", new Color(60, 150, 80));
	private final JButton bSubir = crearBoton("Subir", new Color(220, 140, 40));
	private final JSlider barra = new JSlider(20, 1000, 20);   //si se sube al tope = allin
	private boolean eraMiTurno = false;  //para poner la barra al mínimo cuando empieza mi turno
	private final JButton bRetirarse = crearBoton("Retirarse", new Color(190, 60, 60));
	
	//el cliente envia las acciones al servidor
	public VentanaPoker(String nombre, ClienteGUI cliente) {
		super("Póker - " + nombre);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		
		//GridLayout hace que todos sean del mismo ancho y se estrechan si cambia la ventana
		JPanel botones = new JPanel(new GridLayout(1, 0, 14, 0));
		botones.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));  //margen alrededor
		botones.setBackground(Panel_de_la_mesa.fondo);
		botones.add(bEmpezar);
		botones.add(bPasar);
		botones.add(barra);
		botones.add(bSubir);
		botones.add(bRetirarse);
		
		bEmpezar.addActionListener(e -> cliente.enviar("EMPEZAR"));  //cada uno envia su accion
		bPasar.addActionListener(e -> cliente.enviar("PASAR"));
		bSubir.addActionListener(e -> {
			if(barra.getValue() == barra.getMaximum()) {
				cliente.enviar("ALLIN");   //todas mis fichas si la barra la pongo a tope
			}else {
				cliente.enviar("SUBIR " + barra.getValue());
			}
		});
		//cuandoo se mueve la barra se cambia el texto del boton
		barra.setPreferredSize(new Dimension(220, 42));
		barra.setBackground(Panel_de_la_mesa.fondo);
		barra.addChangeListener(e -> textoSubir());
		bRetirarse.addActionListener(e -> cliente.enviar("RETIRARSE"));
		
		add(mesa, BorderLayout.CENTER);
		add(botones, BorderLayout.SOUTH);
		actualizarBotones(null);
		pack();
		setMinimumSize(new Dimension(720, 480)); //lo más peqeuño posible que se puede ver para leer bien
		setLocationRelativeTo(null);   //centrada en la pantalla
	}
	
	// cuando llega un estado nuevo se vuelve a dibujar la mesa y se activan los botones
	public void actualizar(EstadoMesa e) {
		mesa.setEstado(e);
		actualizarBotones(e);
	}
	
	private void actualizarBotones(EstadoMesa e) {
		if(e == null) {
			bEmpezar.setEnabled(false);
			bPasar.setEnabled(false);
			bSubir.setEnabled(false);
			barra.setEnabled(false);
			bRetirarse.setEnabled(false);
			return;
		}
		boolean miTurno = e.jugadores.get(e.miPosicion).esSuTurno;
		boolean sePuedeEmpezar = e.fase.equals("ESPERANDO...") || e.fase.equals("FIN MANO");
		bEmpezar.setEnabled(sePuedeEmpezar && e.jugadores.size() >= 2);
		bPasar.setEnabled(miTurno);
		int misFichas = e.jugadores.get(e.miPosicion).fichas;
		int maximo = misFichas - e.paraIgualar;   //lo max que puedo poner ademas de igualar
		boolean puedoPonerMas = miTurno && maximo > 0;
		if(puedoPonerMas) {
			int minimo;
			if(e.puedoSubir) {
				minimo = Math.min(20, maximo); //min 20 o all in si no llega
			}else {
				minimo = maximo;     //solo queda all in
			}
			barra.setMaximum(maximo);
			barra.setMinimum(minimo);
			if(!eraMiTurno) {
				barra.setValue(minimo);  //la barra tiene se reinicia cuando me toca
			}
		}
		barra.setEnabled(puedoPonerMas);
		bSubir.setEnabled(puedoPonerMas);
		eraMiTurno = miTurno;
		textoSubir();
		bRetirarse.setEnabled(miTurno);
		if(e.paraIgualar == 0) {
			bPasar.setText("Pasar");
		}else {
			bPasar.setText("Igualar " + e.paraIgualar);  //cambia segun lo que falte
		}
	}
	
	//el boton dice lo que subes o all in si la barra esta a tope
	private void textoSubir() {
		if(barra.getValue() == barra.getMaximum()) {
			bSubir.setText("All-in");
		}else {
			bSubir.setText("Subir " + barra.getValue());
		}
	}
	
	
	// el boton con su propio color y las esquinas redondeadas
	private static JButton crearBoton(String texto, Color color) {
		JButton b = new JButton(texto) {
			protected void paintComponent(Graphics graf) {
				Graphics2D g = (Graphics2D) graf;
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				Color c;
				if(isEnabled()) {
					c = color;
				}else {
					c = new Color(70, 75, 85);   //color gris si está activado
				}
				if(getModel().isPressed()) {
					c = c.darker();
				}else if(getModel().isRollover() && isEnabled()) {
					c = c.brighter();
				}
				g.setColor(c);
				g.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
				if(isEnabled()) {
					g.setColor(Color.WHITE);
				}else {
					g.setColor(new Color(150, 150, 150));
				}
				g.setFont(getFont());
				FontMetrics fm = g.getFontMetrics();
				g.drawString(getText(), (getWidth() - fm.stringWidth(getText()))/2, (getHeight() + fm.getAscent() - fm.getDescent())/2);
			}
		};
		
		b.setFont(new Font("SansSerif", Font.BOLD, 15));
		b.setPreferredSize(new Dimension(160, 42));
		b.setContentAreaFilled(false);                   //lo pinto yo
		b.setBorderPainted(false);
		b.setFocusPainted(false);
		b.setCursor(new Cursor(Cursor.HAND_CURSOR));
		return b;
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}
