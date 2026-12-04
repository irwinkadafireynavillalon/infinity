"""Ejecutar pruebas rápidas de los módulos."""
import sys
import traceback
from pathlib import Path

IA_DIR = Path(__file__).resolve().parents[3]
if str(IA_DIR) not in sys.path:
    sys.path.insert(0, str(IA_DIR))


def check_func(module, func_name):
    try:
        func = getattr(module, func_name)
    except AttributeError:
        print(f"[ERROR] {module.__name__} no tiene la función {func_name}")
        return False
    try:
        result = func()
        if result is False:
            print(f"[FAIL] {module.__name__}.{func_name} devolvió False")
            return False
        print(f"[OK] {module.__name__}.{func_name} -> {result}")
        return True
    except Exception:
        print(f"[EXCEPTION] {module.__name__}.{func_name}")
        traceback.print_exc()
        return False


def main():
    success = True
    import modulos.Seguridad.verificacion.pruebas_automaticas as pa
    success &= check_func(pa, "ejecutar_pruebas")
    import modulos.Seguridad.verificacion.validador_cambios as vc
    success &= check_func(vc, "validar_cambios")
    import modulos.Seguridad.seguridad.lista_permitidos as lp
    import modulos.Seguridad.seguridad.autorizacion as auth
    if hasattr(auth, "es_autorizado") and hasattr(lp, "SIN_PREGUNTAR"):
        print("[INFO] seguridad.autorizacion.es_autorizado está presente")
    import modulos.Infinity.audio_voz.grabar_voz as gv
    gv.grabar()
    import modulos.Infinity.audio_voz.transcribir_a_texto as tt
    tt.transcribir()
    import modulos.Infinity.audio_voz.texto_a_voz as tv
    tv.sintetizar("hola")
    import modulos.Sistema.orquestador.nix_droid.gestor_paquetes as gp
    gp.proponer_instalacion("example")
    print("Todas las llamadas realizadas.")
    sys.exit(0 if success else 1)


if __name__ == "__main__":
    main()
