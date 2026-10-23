package br.com.estoque.domain.purchasing;

/**
 * CNPJ validado pelos dígitos verificadores. Aceita o formato alfanumérico (vigente desde julho/2026):
 * 12 caracteres [0-9A-Z] + 2 dígitos; cada caractere vale (código ASCII − 48), o que mantém o cálculo antigo para números.
 */
public record Cnpj(String value) {
  private static final int[] W1={5,4,3,2,9,8,7,6,5,4,3,2}, W2={6,5,4,3,2,9,8,7,6,5,4,3,2};

  public Cnpj {
    if(value==null) throw new IllegalArgumentException("CNPJ é obrigatório.");
    value=value.replaceAll("[.\\-/\\s]","").toUpperCase();
    if(!value.matches("[0-9A-Z]{12}[0-9]{2}")||value.chars().distinct().count()==1
       ||digit(value,W1)!=value.charAt(12)-'0'||digit(value,W2)!=value.charAt(13)-'0')
      throw new IllegalArgumentException("CNPJ inválido.");
  }
  private static int digit(String v,int[] weights){
    int sum=0; for(int i=0;i<weights.length;i++) sum+=(v.charAt(i)-'0')*weights[i];
    int r=sum%11; return r<2?0:11-r;
  }
  public String formatted(){return value.substring(0,2)+"."+value.substring(2,5)+"."+value.substring(5,8)+"/"+value.substring(8,12)+"-"+value.substring(12);}
}
