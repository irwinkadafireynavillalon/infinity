"""
instalar_definitivo.py
Deja Definitivo listo la primera vez: revisa Python, prepara los modelos y revisa
el motor de IA. Reglas:
  - No instala nada por su cuenta: si falta algo, PROPONE el comando y espera tu "sí".
  - La descarga de modelos usa internet, así que pregunta antes.
  - El informe final dice la verdad: si algo falta, dice que falta.
Uso:  python3 instalacion/instalar_definitivo.py
"""
import importlib.util
import sys
from pathlib import Path

IA_DIR = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(IA_DIR))

from modulos.Infinity.ia_locales.configuracion_ia_local import modelos_disponibles
from modulos.Infinity.ia_locales.descargador_modelos import preparar_todos

VERSION_MINIMA_PYTHON = (3, 9)
COMANDO_MOTOR_IA = "pip install llama-cpp-python"


def pedir_si(pregunta: str) -> bool:
    """Pregunta sí/no. Cualquier otra cosa cuenta como NO."""
    try:
        respuesta = input(f"{pregunta} [s/N]: ").strip().lower()
    except EOFError:
        return False
    return respuesta in ("s", "si", "sí", "y", "yes")


def python_suficiente() -> bool:
    return sys.version_info >= VERSION_MINIMA_PYTHON


def motor_ia_instalado() -> bool:
    return importlib.util.find_spec("llama_cpp") is not None


def instalar(interactivo: bool = True) -> dict:
    """Corre los pasos y devuelve un informe con lo que de verdad pasó."""
    def confirmar(modelo):
        if not interactivo:
            return False
        return pedir_si(f"Descargar {modelo['modelo_real']} (usa internet)?")

    informe = {
        "python_ok": python_suficiente(),
        "modelos_preparados": preparar_todos(confirmar_descarga=confirmar),
        "motor_ia_instalado": motor_ia_instalado(),
        "comando_propuesto_motor_ia": None,
    }
    if not informe["motor_ia_instalado"]:
        informe["comando_propuesto_motor_ia"] = COMANDO_MOTOR_IA
    informe["modelos_disponibles"] = modelos_disponibles()
    informe["listo_para_conversar"] = bool(
        informe["python_ok"]
        and informe["motor_ia_instalado"]
        and informe["modelos_disponibles"].get("conversacion")
    )
    return informe


def mostrar(informe: dict) -> None:
    print("== Informe de instalación de Definitivo ==")
    print(f"Python suficiente: {'sí' if informe['python_ok'] else 'NO'}")
    for funcion, datos in informe["modelos_preparados"].items():
        extra = f" ({datos['motivo']})" if datos.get("motivo") else ""
        print(f"Modelo {funcion}: {datos['estado']}{extra}")
    print(f"Motor de IA instalado: {'sí' if informe['motor_ia_instalado'] else 'NO'}")
    if informe["comando_propuesto_motor_ia"]:
        print(f"  Para instalarlo, corre tú este comando: {informe['comando_propuesto_motor_ia']}")
    print(f"Listo para conversar: {'SÍ' if informe['listo_para_conversar'] else 'NO todavía'}")


def principal() -> int:
    informe = instalar(interactivo=True)
    mostrar(informe)
    return 0 if informe["listo_para_conversar"] else 1


if __name__ == "__main__":
    sys.exit(principal())
