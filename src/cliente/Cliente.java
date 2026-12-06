package cliente;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Scanner;

import modelo.EstadoMesa;
import servidor.Servidor;

//cliente para probar el servidor antes de hacer la interfaz
public class Cliente {
	public static void main(String[] args) {
		Scanner sc = new Scanner(System.in);
		System.out.println("Tu nombre: ");
		String nombre = sc.nextLine().trim();
		
		try(Socket s = new Socket("localhost", Servidor.puerto);
			ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
			ObjectInputStream in = new ObjectInputStream(s.getInputStream())) {
				
			s.setTcpNoDelay(true);    //para enviar cada acción al instante
			out.writeObject(nombre);
			out.flush();
			
			//El hilo receptor -> el que muestra cada estado que llega
			Thread receptor = new Thread(new Runnable() {
				@Override
				public void run() {
					try {
						while(true) {
							Object o = in.readObject();
							if(o instanceof EstadoMesa) {
								mostrar((EstadoMesa) o);
							}else {
								System.out.println(o);   //mensaje de error
							}
						}
					}catch(IOException | ClassNotFoundException e) {
						System.out.println("Conexión cerrada.");
					}
				}
			});
			receptor.setDaemon(true);
			receptor.start();
			
			System.out.println("Comandos: e = empezar, p = pasar/igualar, s = subir, r = retirarse, q = salir");
			while(true) {
				String c = sc.nextLine().trim();
				String accion;
				if(c.equals("e")) {
					accion = "EMPEZAR";
				}else if(c.equals("p")) {
					accion = "PASAR";
				}else if(c.equals("s")) {
					accion = "SUBIR";
				}else if(c.equals("r")) {
					accion = "RETIRARSE";
				}else if(c.equals("q")) {
					break;
				}else {
					continue;
				}
				out.writeObject(accion);
				out.flush();
			}
		}catch(IOException e) {
			System.out.println("No se puede conectar con el servidor.");
		}
	}
	
	
	//Dibuja la mesa en texto
	static void mostrar(EstadoMesa e) {
		System.out.println("\n========== " + e.fase + " ==========");
		System.out.println("Mesa: " + e.comunes + "   Bote: " + e.bote);
		for(int i = 0; i < e.jugadores.size(); i++) {
			EstadoMesa.infoJugador j = e.jugadores.get(i);
			
			String cartas;
			if(j.cartas == null) {
				cartas = "[?? ??]";
			}else {
				cartas = j.cartas.toString();
			}
			
			String indicadorTurno;
			if(j.esSuTurno) {
				indicadorTurno = " > ";
			}else {
				indicadorTurno = "   ";
			}
			
			String etiquetaPropia = "";
			if(i == e.miPosicion) {
				etiquetaPropia = " (tú)";
			}
			
			String etiquetaRetirado = "";
			if(j.retirado) {
				etiquetaRetirado = " [retirado]";
			}
			
			String linea = indicadorTurno + j.nombre + etiquetaPropia + " fichas: " + j.fichas + " apuesta: " + j.apuesta + " " + cartas + etiquetaRetirado;
			System.out.println(linea);
		}
		
		System.out.println(e.mensaje);
		EstadoMesa.infoJugador yo = e.jugadores.get(e.miPosicion);
		if(yo.esSuTurno) {
			String accionP;
			if(e.paraIgualar == 0) {
				accionP = "pasar";
			}else {
				accionP = "igualar" + e.paraIgualar;
			}
			
			String opcionSubir = "";
			if(e.puedoSubir) {
				opcionSubir = ", s = subir 20";
			}
			
			String menu = "TU TURNO -> p = " + accionP + opcionSubir + ", r = retirarse";
			System.out.println(menu);
		}
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}
