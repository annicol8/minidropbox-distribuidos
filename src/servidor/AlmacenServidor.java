package servidor;

import java.io.*;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import compartido.*;
import xml.InventarioXml;


public class AlmacenServidor {
	
	private final File carpeta;
	private final Map<String, InfoFichero> indice = new ConcurrentHashMap<>();
	private final File xmlEstado;
	private final Object lock = new Object();
	
	public AlmacenServidor(File carpeta, File xmlEstado) throws IOException {
		this.carpeta = carpeta;
		this.xmlEstado = xmlEstado;
		if (!carpeta.exists()) {
			carpeta.mkdirs();
		}
		borrarTemporales();
		cargarIndice();
		guardarXml();
	}
	
	private void borrarTemporales() {
		File[] ficheros = carpeta.listFiles();
		if (ficheros == null) {
			return;
		}
		
		for (File f: ficheros) {
			if (f.isFile() && f.getName().endsWith(".tmp")) {
				if (!f.delete()) {
					System.err.println("No se pudo borrar el temporal " + f.getName());
				}
			}
		}
	} 
	
	public List<InfoFichero> listar() {
		synchronized (lock){
			try {
				cargarIndice();
				guardarXml();
			} catch (IOException e) {
				System.err.println("No se pudo refrescar el almacén: " + e.getMessage());
			}
			return new ArrayList<>(indice.values());
		}
	}
	
	public InfoFichero obtener(String nombre) {
		synchronized (lock) {	
			return indice.get(nombre);
		}
	}
	
	public File getFichero(String nombre) {
		return new File(carpeta, nombre);
	}
	
	public File crearTemporal(String nombre) {
		return new File(carpeta, nombre + "." + Thread.currentThread().getName() + ".tmp");
	}
	
	// convierte el temporal en el fichero definitivo. Devuelve false si ya hay una versión igual o más actual
	public boolean confirmarSubida(String nombre, File tmp, long fecha) throws IOException {
		String hash = Hash.sha256(tmp);
		long tam = tmp.length();
		
		if (!tmp.setLastModified(fecha)) {
			throw new IOException("No se pudo ajustar la fecha de " + nombre);
		}
		
		File destino = getFichero(nombre);
		
		synchronized(lock) {
			InfoFichero actual = indice.get(nombre);
			if (actual != null && actual.getFecha() >= fecha) {
				return false;
			}
			
			if (destino.exists() && !destino.delete()) {
				throw new IOException("No se pudo reemplazar " + nombre + " (¿en uso?)");
            }
			if (!tmp.renameTo(destino)) {
				indice.remove(nombre);
				throw new IOException("No se pudo renombrar el temporal de " + nombre);
            }
			
			indice.put(nombre, new InfoFichero(nombre, tam, fecha, hash));
			guardarXml();
		}
		return true;
	}
	
	private void cargarIndice() throws IOException{
		Map<String, InfoFichero> guardado = new HashMap<>();
		try {
			for (InfoFichero info: InventarioXml.leerDesdeArchivo(xmlEstado)) {
				guardado.put(info.getNombre(), info);
			}
		}catch(IOException e) {
			System.err.println("No se puede leer el xml: "+ e.getMessage());
		}
		
		File[] ficheros = carpeta.listFiles();
		if(ficheros == null) {
			throw new IOException("No se pudo leer la carpeta: "+carpeta);
		}
		
		indice.clear();
		int reutilizados = 0;
		for (File f : ficheros) {
			if (!f.isFile() || !Protocolo.esNombreValido(f.getName())) {
				continue;
			}
			
			InfoFichero previo = guardado.get(f.getName());
			if (previo != null && previo.getTamano() == f.length() && previo.getFecha() == f.lastModified() && previo.getHash() != null && !previo.getHash().isEmpty()) {
				indice.put(f.getName(), previo);
				reutilizados++;

			} else {
				indice.put(f.getName(), new InfoFichero(f.getName(), f.length(), f.lastModified(), Hash.sha256(f)));
			}
		}
		System.out.println("Índice: " + reutilizados + " ficheros recuperados del XML, " + (indice.size() - reutilizados) + " con hash recalculado");
	}
	
	private void guardarXml() {
		File tmp = new File(xmlEstado.getPath()+ ".tmp");
		try {
			InventarioXml.guardarEnArchivo(new ArrayList<>(indice.values()), tmp);
			try {
				Files.move(tmp.toPath(), xmlEstado.toPath(), StandardCopyOption.ATOMIC_MOVE);
			}catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp.toPath(), xmlEstado.toPath(), StandardCopyOption.REPLACE_EXISTING);
			}
		}catch (IOException e) {
			System.err.println("No se pudo guardar " + xmlEstado.getName() + ": " + e.getMessage());
		} finally {
			if (tmp.exists()) {
				tmp.delete();
			}
		}
	}
	
 }
