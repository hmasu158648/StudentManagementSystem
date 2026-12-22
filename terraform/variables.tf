variable "my_ip_cidr" {
  description = "SSH接続を許可する自分のIPアドレス（例: 203.0.113.10/32）"
  type        = string

  validation {
    condition     = can(cidrhost(var.my_ip_cidr, 0)) && endswith(var.my_ip_cidr, "/32")
    error_message = "IPアドレス1つを /32 付きで指定してください（例: 203.0.113.10/32）。"
  }
}

# ephemeral を付けると、stateにもplanファイルにも保存されない
variable "db_password" {
  description = "RDSのマスターユーザー（root）のパスワード"
  type        = string
  sensitive   = true
  ephemeral   = true
}

# パスワードはstateに残らず変更を検知できないため、変更時はこの番号を1増やす
variable "db_password_version" {
  description = "DBパスワードの版番号"
  type        = number
  default     = 1
}

variable "allow_ssh_from_anywhere" {
  description = "SSH（22番）をすべてのIPに開けるか。GitHub Actionsでデプロイする間だけtrueにする"
  type        = bool
  default     = false
}
