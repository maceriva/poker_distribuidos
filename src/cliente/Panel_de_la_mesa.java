package cliente;

import java.awt.*;
import javax.swing.JPanel;
import java.util.List;

import modelo.Carta;
import modelo.EstadoMesa;


//Aquí irá el panel de la mesa
//se dibuja todo lo que se ve de la partida a partir del último EstadoMesa recibido
//el tapete, las cartas comunes, el bote y los jugadores sentados alrededor
//Cada vez que llega un estado nuevo se llama a setEstado() y se vuelve a dibujar con repaint()
public class Panel_de_la_mesa extends JPanel{
	
	//Colores de la interfaz
	static final Color fondo = new Color(18, 24, 33);
	static final Color tapete = new Color(21, 112, 66);
	static final Color tapeteOscuro = new Color(10, 70, 40);
	static final Color madera = new Color(95, 55, 30);
	static final Color dorado = new Color(240, 190, 70);
	static final Color caja = new Color(0, 0, 0, 150);    //negro semitransparente
	
	//Tamaño de las cartas
	static final int anchoCarta = 58;
	static final int altoCarta = 84;
	
	private EstadoMesa estado;    //lo ultimo que ha mandado el servidor
	
	//constructor
	public Panel_de_la_mesa() {
		setBackground(fondo);
		setPreferredSize(new Dimension(1000, 640));
	}
	
	//se llama desde la ventana cada vez que llega un nuevo estado
	public void setEstado(EstadoMesa estado) {
		this.estado = estado;
		repaint();    
	}
	
	protected void paintComponent(Graphics graf) {
		super.paintComponent(graf);
		Graphics2D g = (Graphics2D) graf;
		
		//esto es para que los bordes redondos y el texto se vea bien en la interfaz
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		
		//como no he encontrado otra manera de reescalar la interfaz
		//se dibuja comosi midiera 1000x640 y luego se pone al tamaño real
		double escala = Math.min(getWidth()/1000.0, getHeight()/640.0);
		g.translate((getWidth()-1000*escala)/2, (getHeight()-640*escala)/2);  //centrado
		g.scale(escala, escala);
		
		int w = 1000, h = 640;
		int cx = w/2, cy = h/2;
		
		dibujarTapete(g, w, h);
		if(estado == null) {
			textoCentrado(g, "Conectando...", cx, cy, new Font("SansSerif", Font.BOLD, 22), Color.WHITE);
			return;
		}
		
		//  cartas comunes, bote y la fase en la que esta la partida
		dibujarComunes(g, cx, cy-10);
		if(estado.bote > 0) {
			dibujarFicha(g, cx-52, cy+66, dorado);
			g.setFont(new Font("SansSerif", Font.BOLD, 20));
			g.setColor(Color.WHITE);
			g.drawString("Bote: " + estado.bote, cx-38, cy+73);
		}
		
		textoCentrado(g, estado.fase, cx, cy - 78, new Font("SansSerif", Font.BOLD,15),new Color(255,255,255,150));
		
		
		//jugadores alrededor de la mesa yo siempre abajo
		int n = estado.jugadores.size();
		for(int k = 0; k < n; k++) {
			int asiento = (k - estado.miPosicion + n) % n;  // 0 = yo, despues en el sentido del reloj
			double angulo = Math.PI/2+asiento*2*Math.PI/n;   //PI/2 = abajo
			int px = cx + (int) (Math.cos(angulo) * (w*0.36));
			int py = cy + (int) (Math.sin(angulo) * (h*0.36));
			dibujarJugador(g, estado.jugadores.get(k), k == estado.miPosicion, px, py, cx, cy);
		}
		
		//mensaje de lo ultimo que ha pasado (arriba)
		dibujarMensaje(g, estado.mensaje, cx, 30);
	}
	
	
	//métodos que son partes de la mesa
	private void dibujarTapete(Graphics2D g, int w, int h) {
		int mx = 60, my = 70; //márgenes
		//Borde de madera
		g.setColor(madera);
		g.fillRoundRect(mx-18, my-18, w-2*mx+36, h-2*my+36, h-2*my+36, h-2*my+36);
		//Tapete verde con degradado (un pco más claro en el centro)
		RadialGradientPaint degradado = new RadialGradientPaint(
				new Point(w/2, h/2), w/2f, new float[] {0f, 1f}, new Color[] {tapete, tapeteOscuro});
		g.setPaint(degradado);
		g.fillRoundRect(mx, my, w-2*mx, h-2*my,h-2*my,h-2*my);
		
		g.setColor(new Color(255,255,255,40));
		g.setStroke(new BasicStroke(2));
		g.drawRoundRect(mx+25, my+25, w-2*mx-50, h-2*my-50, h-2*my-50, h-2*my-50);
	}
	
	//las 5 cartas del centro, huecos vacíos = contorno
	private void dibujarComunes(Graphics2D g, int cx, int cy) {
		int separacion = 8;
		int total = 5 *anchoCarta + 4 *separacion;
		int x = cx - total/2, y=cy-altoCarta/2;
		for(int i = 0; i < 5; i++) {
			int xi = x+i*(anchoCarta + separacion);
			if(i < estado.comunes.size()) {
				dibujarCarta(g, estado.comunes.get(i), xi, y);
			}else {
				g.setColor(new Color(255,255,255,35));
				g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[] {6,6},0));
				g.drawRoundRect(xi, y, anchoCarta, altoCarta, 10, 10);
			}
		}
		
	}
	
	//un jugador: sus cartas, una caja con nombre y fichas y su apuesta en el centro
	private void dibujarJugador(Graphics2D g, EstadoMesa.infoJugador j, boolean soyYo, int px, int py, int cx, int cy) {
		boolean esperando = estado.fase.startsWith("ESPERANDO");
		
		//posición de las cartas depende de cómo esté sentado en la mesa
		//si se ven, boca arriba; si sigue en la mano pero no se ven, boca abajo
		if(!esperando && !(j.retirado && j.cartas == null)) {
			int caja0;
			if(py >= cy) {
				caja0 = py -62 -altoCarta/2;
			}else {
				caja0 = py +40;
			}
			for(int i = 0; i < 2; i++) {
				int x = px - anchoCarta - 3 + i * (anchoCarta+6);
				if(j.cartas != null) {
					dibujarCarta(g, j.cartas.get(i), x, caja0);
				}else if(!j.retirado) {
					dibujarBocaAbajo(g, x, caja0);
				}
			}
		}
		
		//caja con el nombre y las fichas
		int bw = 150, bh = 54;
		int bx = px - bw / 2, by = py - bh / 2 + 6;
		g.setColor(caja);
		g.fillRoundRect(bx, by, bw, bh, 18, 18);
		if(j.esSuTurno) {                            //borde dorado = le toca hablar
			g.setColor(dorado);
			g.setStroke(new BasicStroke(3));
			g.drawRoundRect(bx, by, bw, bh, 18, 18);
			dibujarReloj(g, bx+bw, by, estado.segundos);  //una cuenta atrás en la esquina
		}else if(soyYo) {
			g.setColor(new Color(120, 180, 255));
			g.setStroke(new BasicStroke(2));
			g.drawRoundRect(bx, by, bw, bh, 18, 18);
		}
		
		Color texto;
		if(j.retirado) {
			texto = new Color(150, 150, 150);
		}else {
			texto = Color.WHITE;
		}
		
		String etiquetaNombre = j.nombre;
		if(soyYo) {
			etiquetaNombre = etiquetaNombre + " (tú)";
		}
		
		textoCentrado(g, etiquetaNombre, px, by + 22, new Font("SansSerif", Font.BOLD,15),texto);
		
		String abajo;
		if(j.retirado && !esperando && !estado.fase.equals("FIN MANO")) {
			if(j.fichas == 0) {
				abajo = "Sin fichas";
			}else {
				abajo = "Retirado";
			}
		}else {
			abajo = j.fichas + " fichas";
		}
		
		Color colorAbajo;
		if(j.retirado) {
			colorAbajo = new Color(150,150,150);
		}else {
			colorAbajo = dorado;
		}
		
		textoCentrado(g, abajo, px, by + 42, new Font("SansSerif", Font.PLAIN,13),colorAbajo);
		
		//apuesta de la fase actual
		if(j.apuesta > 0) {
			int arriba;         
			if(py >= cy) {
				arriba = py -62;     //las fichas se colocan encima de las cartas
			}else {
				arriba = py + 40 + altoCarta/2;
			}
			
			int alLado;
			if(px <= cx) {
				alLado = px + anchoCarta + 25;  //al lado de las cartas
			}else {
				alLado = px - anchoCarta - 45;
			}
			
			dibujarFicha(g, alLado-10, arriba, new Color(200, 50, 50));
			g.setFont(new Font("SansSerif", Font.BOLD,14));
			g.setColor(Color.WHITE);
			g.drawString(String.valueOf(j.apuesta), alLado+6, arriba+5);
		}
	}
	
	
	// --- métodos que crean los elementos peqeuños ---
	//mayor fuente de conocimeinto para crear los elementos = Studocu
	
	//carta de fondo blanco con el valor arriba izq y el palo en grande
	static void dibujarCarta(Graphics2D g, Carta c, int x, int y) {
		g.setColor(new Color(0, 0, 0, 70));
		g.fillRoundRect(x+3, y+3, anchoCarta, altoCarta, 10, 10);
		g.setColor(Color.WHITE);
		g.fillRoundRect(x, y, anchoCarta, altoCarta, 10, 10);
		g.setColor(new Color(200, 200, 200));
		g.setStroke(new BasicStroke(1));
		g.drawRoundRect(x, y, anchoCarta, altoCarta, 10, 10);
		
		Color color;
		if(c.esRoja()) {
			color = new Color(200, 30, 40);
		}else {
			color = new Color(25, 25, 25);
		}
		g.setColor(color);
		g.setFont(new Font("SansSerif", Font.BOLD, 16));
		g.drawString(c.getNombreValor(), x+6, y+19);
		g.setFont(new Font("SansSerif", Font.PLAIN, 14));
		g.drawString(c.getSimboloPalo(), x+6, y+35);
		textoCentrado(g, c.getSimboloPalo(), x+anchoCarta/2+4, y+altoCarta/2+20, new Font("SansSerif", Font.PLAIN, 34), color);
	}
	
	//método que escribe un texto centrado horizontalmente en x
	static void textoCentrado(Graphics2D g, String texto, int x, int y, Font fuente, Color color) {
		g.setFont(fuente);
		g.setColor(color);
		int ancho = g.getFontMetrics().stringWidth(texto);
		g.drawString(texto, x-ancho/2, y);
	}
	
	//método que dibuja una carta boca abajo -> azul con un rombo
	static void dibujarBocaAbajo(Graphics2D g, int x, int y) {
		g.setColor(new Color(0, 0, 0, 70));
		g.fillRoundRect(x+3, y+3, anchoCarta, altoCarta, 10, 10);
		g.setColor(new Color(35, 60, 140));
		g.fillRoundRect(x, y, anchoCarta, altoCarta, 10, 10);
		g.setColor(Color.WHITE);
		g.setStroke(new BasicStroke(2));
		g.drawRoundRect(x+4, y+4, anchoCarta-8, altoCarta-8, 8, 8);
		Polygon rombo = new Polygon(
				new int[] {x+anchoCarta/2, x+anchoCarta-14, x+anchoCarta/2, x+14},
				new int[] {y+16, y+altoCarta/2, y+altoCarta-16, y+altoCarta/2}, 4);
		g.setColor(new Color(90, 120, 210));
		g.fillPolygon(rombo);
	}
	
	//método que dibuja la ficha de póker
	static void dibujarFicha(Graphics2D g, int x, int y, Color color) {
		int r = 11;
		g.setColor(color);
		g.fillOval(x-r, y-r, 2*r, 2*r);
		g.setColor(Color.WHITE);
		g.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[] {4,4}, 0));
		g.drawOval(x-r+2, y-r+2, 2*r-4, 2*r-4);
	}
	
	//método que dibuja el círculo con los segundos que queda
	//he puesto también que se ponga en rojo cuando falten 10 segundos
	private static void dibujarReloj(Graphics2D g, int x, int y, int segundos) {
		if(segundos <= 0) {
			return;
		}
		Color color;
		if(segundos <= 10) {
			color = new Color(200, 50, 50);
		}else {
			color = new Color(40, 40, 40);
		}
		g.setColor(color);
		g.fillOval(x-16, y-16, 32, 32);
		g.setColor(Color.WHITE);
		g.setStroke(new BasicStroke(2));  //gordura del contorno
		g.drawOval(x-16, y-16, 32, 32);
		textoCentrado(g, String.valueOf(segundos), x, y+5, new Font("SansSerif", Font.BOLD, 14), Color.WHITE);
	}
	
	//método que dibuja los mensajes
	private void dibujarMensaje(Graphics2D g, String mensaje, int cx, int y) {
		if(mensaje == null) return;
		String[] lineas = mensaje.split("\n");   //indica que el mensaje puede tener varias lineas
		g.setFont(new Font("SansSerif", Font.BOLD, 15));
		int ancho = 0; 
		for(String linea : lineas) {
			ancho = Math.max(ancho, g.getFontMetrics().stringWidth(linea));
		}
		ancho += 40;
		int alto = 32 + (lineas.length - 1) * 20;
		g.setColor(new Color(0, 0, 0, 170));
		g.fillRoundRect(cx-ancho/2, y-20, ancho, alto, 16, 16);
		for(int i = 0; i < lineas.length; i++) {
			textoCentrado(g, lineas[i], cx, y+1 + i*20, g.getFont(), Color.WHITE);
		}
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	

}
