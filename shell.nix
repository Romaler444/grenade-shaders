{
  nixpkgs ? builtins.fetchTarball "https://github.com/NixOS/nixpkgs/archive/a349d4b3ce421fa2a68b233bf13609665ebf0884.tar.gz",
}:

let
  pkgs = import nixpkgs {
    system = "x86_64-linux";
    config = { allowUnfree = false; };
    overlays = [ ];
  };
in
pkgs.mkShellNoCC {
  name = "grenade-shaders";
  packages = [ pkgs.jdk25 pkgs.python3 pkgs.curl ];
}
