"""Exportación de comparación desde PostgreSQL. Uso: python exportar_dbf.py PLANTILLAS.zip DIRECTORIO_NUEVO.
Usa PGDATABASE, PGHOST, PGPORT, PGUSER y autenticación habitual de psql.
VSIAF_API_URL indica la API que publica el contexto institucional (por defecto http://localhost:8080/api).
PSQL puede indicar la ruta del ejecutable. Requiere dbfread para la verificación independiente.
"""
import datetime as dt
import json
import os
from pathlib import Path
import struct
import subprocess
import sys
import tempfile
import zipfile
from urllib.request import Request, urlopen
from decimal import Decimal
from dbfread import DBF

TABLAS = ('OFICINA', 'RESP', 'CODCONT', 'AUXILIAR', 'ACTUAL', 'ESTADO', 'ORGANISMO_FIN',
          'CLA_DEPTS', 'MES', 'UNIDADADMIN', 'ENTIDADES', 'CONFIG')


def leer_snapshot():
    api = os.getenv('VSIAF_API_URL', 'http://localhost:8080/api').rstrip('/')
    solicitud = Request(api+'/activos-fijos/contexto')
    token = os.getenv('VSIAF_API_TOKEN')
    if token:
        from urllib.parse import urlsplit
        destino = urlsplit(api)
        if destino.scheme != 'https' and (destino.scheme != 'http' or destino.hostname not in ('localhost', '127.0.0.1', '::1')):
            raise ValueError('La API remota requiere HTTPS')
        solicitud.add_unredirected_header('Authorization', 'Bearer ' + token)
    with urlopen(solicitud, timeout=10) as respuesta:
        contexto = json.load(respuesta)
    vistas = (Path(__file__).resolve().parents[1] / 'sql/08_vistas_dbf.sql').read_text('utf8')
    consultas = [f"select jsonb_build_object('{t}', coalesce(jsonb_agg(v), '[]')) from dbf_{t} v;" for t in TABLAS]
    sql = ("set vsiaf.entidad = :'entidad';\nset vsiaf.unidad = :'unidad';\nset vsiaf.usuario = :'usuario';\n" + vistas +
           "\nbegin isolation level repeatable read read only;\n" + "\n".join(consultas) + "\ncommit;")
    args = [os.environ.get('PSQL','psql'), '-XqAtw', '-v', 'ON_ERROR_STOP=1',
            '-v', 'entidad='+contexto['entidad'],
            '-v', 'unidad='+contexto['codigo'], '-v', 'usuario='+contexto['usuario']]
    out = subprocess.run(args,input=sql.encode(),stdout=subprocess.PIPE,check=True,
                         env={**os.environ,'PGCLIENTENCODING':'UTF8'}).stdout
    tablas = {}
    for linea in out.decode('utf8').split('\n'):
        if linea:
            tablas.update(json.loads(linea,parse_float=Decimal))
    if len(tablas['CONFIG']) != 1 or tablas['CONFIG'][0]['DESCUNI'] != contexto['nombre']:
        raise ValueError('El contexto efectivo de Spring no coincide con la unidad de PostgreSQL')
    comprobar_relaciones(tablas)
    return tablas


def comprobar_relaciones(tablas):
    claves = {
        'OFICINA': ('ENTIDAD','UNIDAD','CODOFIC'), 'RESP': ('ENTIDAD','UNIDAD','CODOFIC','CODRESP'),
        'CODCONT': ('CODCONT',), 'AUXILIAR': ('ENTIDAD','UNIDAD','CODCONT','CODAUX'),
        'ACTUAL': ('ENTIDAD','UNIDAD','CODIGO'), 'ESTADO': ('CODESTADO',),
        'CLA_DEPTS': ('CODIGO',), 'MES': ('MES',), 'ORGANISMO_FIN': ('GESTION','OF'),
        'ENTIDADES': ('ENTIDAD',), 'UNIDADADMIN': ('ENTIDAD','UNIDAD'), 'CONFIG': ('ENTIDAD','UNIDAD','USUARIO')
    }
    indices = {}
    for tabla, campos in claves.items():
        filas = tablas[tabla]
        indice = {tuple(f[c].strip().upper() if c == 'CODIGO' and tabla == 'ACTUAL' and f[c] else f[c] for c in campos) for f in filas}
        if len(indice) != len(filas):
            raise ValueError(f'Clave funcional duplicada en {tabla}')
        indices[tabla] = indice
    def referencia(fila, tabla):
        if tuple(fila[c] for c in claves[tabla]) not in indices[tabla]:
            raise ValueError(f'Referencia ausente a {tabla}')
    for tabla in ('CONFIG','OFICINA','AUXILIAR','ACTUAL'):
        for fila in tablas[tabla]:
            referencia(fila, 'UNIDADADMIN')
    for fila in tablas['UNIDADADMIN']:
        referencia(fila,'ENTIDADES')
    for fila in tablas['RESP']:
        referencia(fila,'OFICINA')
        if fila['COD_EXP'] is not None:
            referencia({'CODIGO':fila['COD_EXP']},'CLA_DEPTS')
    for fila in tablas['AUXILIAR']:
        referencia(fila,'CODCONT')
    organismos = {f['OF'] for f in tablas['ORGANISMO_FIN']}
    for fila in tablas['ACTUAL']:
        for tabla in ('CODCONT','RESP','OFICINA','ESTADO'):
            referencia(fila,tabla)
        if fila['CODAUX'] is not None:
            referencia(fila,'AUXILIAR')
        if fila['ORG_FIN'] is not None and fila['ORG_FIN'] not in organismos:
            raise ValueError('ORG_FIN sin correspondencia')
        if fila['API_ESTADO'] not in (1,3):
            raise ValueError('Estado de ACTUAL pendiente de verificar')



def escribir_tabla(destino, nombre, original, filas):
    header = bytearray(original[:struct.unpack_from('<H',original,8)[0]])
    campos = []
    pos = 32
    while header[pos] != 13:
        campos.append((header[pos:pos+11].split(b'\0')[0].decode(),chr(header[pos+11]),header[pos+16],header[pos+17]))
        pos += 32
    encoding = {2:'cp850',3:'cp1252'}[header[29]]
    fecha = dt.date.today()
    header[1:4] = bytes([fecha.year-1900,fecha.month,fecha.day])
    struct.pack_into('<I',header,4,len(filas))
    header[28] &= 0xfe  # No hay índice estructural asociado a las nuevas filas.
    memo = bytearray(512)
    struct.pack_into('>H',memo,6,512)
    with (destino/(nombre+'.DBF')).open('xb') as dbf:
        dbf.write(header)
        for fila in filas:
            registro = bytearray(b' ')
            for campo,tipo,ancho,dec in campos:
                v = fila[campo]
                dato = b''
                if tipo=='L':
                    dato = b'?' if v is None else b'T' if v else b'F'
                elif v is not None:
                    if tipo=='C':
                        dato = v.encode(encoding)
                    elif tipo=='D':
                        dato = dt.date.fromisoformat(v).strftime('%Y%m%d').encode()
                    elif tipo=='N':
                        num = Decimal(v)
                        fmt = f'{num:.{dec}f}'
                        if Decimal(fmt)!=num:
                            raise ValueError(f'{nombre}.{campo}: pérdida de precisión')
                        dato = fmt.encode().rjust(ancho)
                    elif tipo=='M':
                        if v:
                            bloque = len(memo)//512
                            contenido = v.encode(encoding)
                            memo.extend(struct.pack('>II',1,len(contenido))+contenido)
                            memo.extend(b'\0'*(-len(memo)%512))
                            dato = str(bloque).encode().rjust(ancho)
                    else:
                        raise ValueError('Tipo DBF desconocido '+tipo)
                if len(dato)>ancho:
                    raise ValueError(f'{nombre}.{campo}: excede ancho {ancho}')
                registro.extend(dato.ljust(ancho))
            assert len(registro)==struct.unpack_from('<H',header,10)[0]
            dbf.write(registro)
        dbf.write(b'\x1a')
    if any(c[1]=='M' for c in campos):
        struct.pack_into('>I',memo,0,len(memo)//512)
        (destino/(nombre+'.FPT')).write_bytes(memo)
    lector = DBF(str(destino/(nombre+'.DBF')),load=True)
    if lector.field_names != [c[0] for c in campos] or len(lector)!=len(filas):
        raise ValueError('El lector independiente discrepa con la cabecera '+nombre)
    offset = 1
    for idx, (campo, tipo, ancho, escala) in enumerate(campos):
        f = lector.fields[idx]
        declarado = struct.unpack_from('<I', original, 32 + idx*32 + 12)[0]
        if (f.name,f.type,f.length,f.decimal_count,f.address) != (campo,tipo,ancho,escala,offset) or declarado != offset:
            raise ValueError(f'{nombre}.{campo}: descriptor u offset incompatible')
        offset += ancho
    if offset != lector.header.recordlen or lector.header.language_driver != original[29]:
        raise ValueError(f'{nombre}: ancho del registro o página de códigos incompatible')
    for vuelta,fila in zip(lector,filas):
        for campo,tipo,_,_ in campos:
            a,b = vuelta[campo],fila[campo]
            if tipo=='N' and a is not None:
                a=Decimal(str(a))
            if tipo=='D' and a is not None:
                a=a.isoformat()
            if tipo in ('C','M'):
                a,b=a or '',b or ''
            if a!=b:
                raise ValueError(f'{nombre}.{campo}: diferencia entre PostgreSQL y dbfread')
    return f'{nombre}: {len(filas)} filas y {len(campos)} campos verificados'


def exportar(plantilla,destino):
    if destino.exists():
        raise FileExistsError('Seleccione un directorio de destino nuevo')
    tablas = leer_snapshot()
    with tempfile.TemporaryDirectory(dir=destino.parent) as temporal, zipfile.ZipFile(plantilla) as fuente:
        salida=Path(temporal)/'tablas'
        salida.mkdir()
        archivos={Path(p).name.upper():p for p in fuente.namelist()}
        informe=[escribir_tabla(salida,t,fuente.read(archivos[t+'.DBF']),tablas[t]) for t in TABLAS]
        informe.append('Exportación de comparación desde PostgreSQL. Sin CDX. ACTUAL.API_ESTADO traduce 0/1 local a 1/3 de FoxPro.')
        (salida/'VERIFICACION.txt').write_text('\n'.join(informe)+'\n',encoding='utf8')
        salida.rename(destino)
        print('\n'.join(informe))


if __name__=='__main__':
    exportar(Path(sys.argv[1]),Path(sys.argv[2]).resolve())
