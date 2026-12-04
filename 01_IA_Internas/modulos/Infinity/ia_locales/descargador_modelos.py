"""
descargador_modelos.py
Deja listos los modelos de IA que necesita Definitivo.

Orden de trabajo para cada modelo:
  1) Si ya está listo en ia_locales/modelos/, no hace nada.
  2) Si existe una copia en el teléfono (almacenamiento compartido, Enpresa-O...),
     la enlaza o la copia. No usa internet.
  3) Solo si no hay copia y hay una dirección de descarga, descarga, y SOLO si
     la persona confirma, porque usa internet.

Regla de oro: un archivo pequeño NO es un modelo. Todo se compara contra un
tamaño mínimo (un archivo de 44 bytes nunca pasa como bueno).
Solo usa la biblioteca estándar de Python: no instala nada.
"""
import os
import shutil
import urllib.error
import urllib.request
from pathlib import Path

from modulos.Infinity.ia_locales.configuracion_ia_local import CARPETA_MODELOS
from modulos.Infinity.ia_locales.manifiesto_modelos import MODELOS


def carpetas_de_busqueda():
    """Dónde buscar copias que ya estén en el teléfono.
    Se puede cambiar con la variable DEFINITIVO_CARPETAS_MODELOS (separadas por ':')."""
    personalizadas = os.environ.get("DEFINITIVO_CARPETAS_MODELOS")
    if personalizadas:
        return [Path(c) for c in personalizadas.split(os.pathsep) if c]
    casa = Path.home()
    return [
        casa / "storage" / "shared" / "modelos",
        Path(__file__).resolve().parents[3] / "models" / "Modelos_GGUF",
        CARPETA_MODELOS,
    ]


def tamano_valido(ruta, minimo: int) -> bool:
    """True solo si el archivo existe y pesa al menos el mínimo."""
    ruta = Path(ruta)
    try:
        return ruta.exists() and ruta.stat().st_size >= minimo
    except OSError:
        return False


def buscar_copia_local(modelo: dict, carpetas=None):
    """Busca una copia válida del modelo. Ignora archivos demasiado pequeños."""
    carpetas = carpetas if carpetas is not None else carpetas_de_busqueda()
    for carpeta in carpetas:
        for nombre in modelo["archivos_locales_conocidos"]:
            candidato = Path(carpeta) / nombre
            if tamano_valido(candidato, modelo["tamano_minimo_bytes"]):
                return candidato
    return None


def dejar_listo_desde_copia(origen, destino) -> str:
    """Enlaza (o copia, si no se puede enlazar) la copia local al destino.
    Si en el destino hay algo inválido, NO se borra: se aparta con otro nombre."""
    origen, destino = Path(origen), Path(destino)
    destino.parent.mkdir(parents=True, exist_ok=True)
    if destino.exists() or destino.is_symlink():
        apartado = destino.with_name(destino.name + ".invalido")
        contador = 1
        while apartado.exists() or apartado.is_symlink():
            contador += 1
            apartado = destino.with_name(f"{destino.name}.invalido{contador}")
        destino.rename(apartado)
    try:
        os.symlink(origen, destino)
        return "enlazado"
    except OSError:
        shutil.copy2(origen, destino)
        return "copiado"


def descargar(url: str, destino, tamano_minimo: int) -> dict:
    """Descarga con reanudación y revisa el tamaño al terminar."""
    destino = Path(destino)
    parte = destino.with_name(destino.name + ".parte")
    destino.parent.mkdir(parents=True, exist_ok=True)
    empezar_en = parte.stat().st_size if parte.exists() else 0
    es_http = url.startswith(("http://", "https://"))
    peticion = urllib.request.Request(url)
    if es_http and empezar_en:
        peticion.add_header("Range", f"bytes={empezar_en}-")
    try:
        with urllib.request.urlopen(peticion, timeout=60) as respuesta:
            continua = bool(es_http and empezar_en and getattr(respuesta, "status", 200) == 206)
            largo = respuesta.headers.get("Content-Length")
            esperado = None
            if largo is not None and str(largo).isdigit():
                esperado = int(largo) + (empezar_en if continua else 0)
            with open(parte, "ab" if continua else "wb") as salida:
                shutil.copyfileobj(respuesta, salida, 1024 * 1024)
    except (urllib.error.URLError, OSError, TimeoutError) as error:
        return {"ok": False, "motivo": f"fallo de descarga: {error}",
                "parte_guardada": parte.exists()}
    tamano = parte.stat().st_size
    if esperado is not None and tamano != esperado:
        return {"ok": False, "bytes": tamano, "parte_guardada": True,
                "motivo": f"descarga incompleta ({tamano} de {esperado} bytes); se puede reanudar"}
    if tamano < tamano_minimo:
        parte.unlink()
        return {"ok": False, "bytes": tamano,
                "motivo": f"el archivo pesa {tamano} bytes y se esperaban al menos "
                          f"{tamano_minimo}; no es un modelo"}
    parte.replace(destino)
    return {"ok": True, "bytes": tamano}


def preparar_modelo(funcion: str, modelo: dict, carpetas=None, confirmar_descarga=None) -> dict:
    """Deja listo UN modelo y cuenta con honestidad lo que pasó."""
    destino = CARPETA_MODELOS / modelo["nombre_proyecto"]
    minimo = modelo["tamano_minimo_bytes"]
    if tamano_valido(destino, minimo):
        return {"funcion": funcion, "estado": "ya_estaba"}
    origen = buscar_copia_local(modelo, carpetas)
    if origen is not None:
        como = dejar_listo_desde_copia(origen, destino)
        return {"funcion": funcion, "estado": como, "origen": str(origen)}
    url = modelo.get("url_descarga")
    if not url:
        return {"funcion": funcion, "estado": "falta",
                "motivo": "no hay copia local ni dirección de descarga confirmada"}
    if confirmar_descarga is None or not confirmar_descarga(modelo):
        return {"funcion": funcion, "estado": "falta",
                "motivo": "descarga no confirmada (usaría internet)",
                "url_verificada": modelo.get("url_verificada", False)}
    resultado = descargar(url, destino, minimo)
    if resultado["ok"]:
        return {"funcion": funcion, "estado": "descargado", "bytes": resultado["bytes"]}
    return {"funcion": funcion, "estado": "fallo", "motivo": resultado["motivo"]}


def preparar_todos(carpetas=None, confirmar_descarga=None) -> dict:
    """Prepara todos los modelos del manifiesto. Por defecto NO descarga nada."""
    return {funcion: preparar_modelo(funcion, modelo, carpetas, confirmar_descarga)
            for funcion, modelo in MODELOS.items()}
