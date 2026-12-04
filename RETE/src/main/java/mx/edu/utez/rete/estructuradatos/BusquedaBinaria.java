package mx.edu.utez.rete.estructuradatos;

import java.util.Comparator;
import java.util.List;

public class BusquedaBinaria {

    public static <T> T buscar(List<T> listaOrdenada, T clave, Comparator<T> comparador) {
        int inicio = 0;
        int fin = listaOrdenada.size() - 1;

        while (inicio <= fin) {
            int medio = inicio + (fin - inicio) / 2;
            T elementoMedio = listaOrdenada.get(medio);
            int comparacion = comparador.compare(elementoMedio, clave);

            if (comparacion == 0) {
                return elementoMedio;
            } else if (comparacion < 0) {
                inicio = medio + 1;
            } else {
                fin = medio - 1;
            }
        }
        return null;
    }
}