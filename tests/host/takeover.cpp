// Whether a root that an older version has used keeps all that was changed in its registry (kernel/src/registry.cpp, "the name before
// 1.0.1"). It needs no files of Windows, but an ARM64 Linux or a phone: scripts/test_takeover.sh.
//
//   takeover write ROOT FORMER NAME [COMPUTER]   changes things, as programs and the shell do, with the shell's key called NAME
//   takeover read ROOT FORMER                    says what is there, under FORMER, too, the name in the older version
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>

#include "fs.hpp"
#include "log.hpp"
#include "registry.hpp"
#include "nt.hpp"
#include "win32k/session.hpp"

using namespace pn;

static const std::u16string kSid = u"S-1-5-21-1385281523-3014575127-2380912836-1000";
static const std::u16string kUser = u"\\REGISTRY\\USER\\" + kSid + u"\\Software\\", kMachine = u"\\REGISTRY\\MACHINE\\SOFTWARE\\";
static const std::u16string kComputer = u"\\REGISTRY\\MACHINE\\SYSTEM\\CurrentControlSet\\Control\\ComputerName\\";

static std::shared_ptr<RegNode> make(const std::u16string& path) {  // with all above it
    std::shared_ptr<RegNode> n;
    bool created;
    for (size_t at = path.find(u'\\', 11); at != std::u16string::npos; at = path.find(u'\\', at + 1)) reg_create(path.substr(0, at), 0, u"", n, created);
    if (reg_create(path, 0, u"", n, created) != 0) std::printf("cannot make %s\n", narrow(path).c_str());
    return n;
}

static void put(RegNode& n, const char16_t* name, const std::u16string& s) {
    const std::u16string z = s + u'\0';
    reg_set_value(n, name, 1, reinterpret_cast<const u8*>(z.data()), z.size() * 2);
}

static std::string text(RegNode& n, const char16_t* name) {
    const RegValue* v = reg_value(n, name);
    if (!v) return "(none)";
    std::u16string s(v->data.size() / 2, 0);
    std::memcpy(s.data(), v->data.data(), s.size() * 2);
    return narrow(s.substr(0, s.find(u'\0')));
}

static void show(const std::u16string& path, const char16_t* name) {
    std::shared_ptr<RegNode> n;
    const bool there = reg_open(path, false, n) == 0;
    std::printf("%s [%s]: %s\n", narrow(path.substr(path.find(u"Software\\") != path.npos ? path.find(u"Software\\") : 10)).c_str(), narrow(name).c_str(),
                there ? text(*n, name).c_str() : "no such key");
}

int main(int argc, char** argv) {
    if (argc < 4) return 2;
    char full[4096];
    if (!realpath(argv[2], full)) return 2;
    const std::string root = full, mode = argv[1];
    const std::u16string former = widen(argv[3]);
    setenv("ORIEL_SCREEN", "/dev/null", 0);
    setenv((narrow(upcase(former)) + "_SCREEN").c_str(), "/dev/null", 0);  // the older version asks for this one
    fs_init(root);
    win32k::session_init(1280, 800, "", {"--root", root});
    win32k::session_register();
    registry_init(root, kSid);
    if (mode == "write") {
        const std::u16string name = widen(argv[4]);
        put(*make(kUser + name + u"\\Shell"), u"Theme", u"dark");
        put(*make(kUser + name + u"\\Icons\\1280x800"), u"VLC.lnk", u"3,4");
        put(*make(kMachine + name), u"NativeImages", u"1");
        put(*make(kUser + u"VideoLAN\\VLC"), u"Version", u"3.0.24");
        const auto many = make(kUser + u"Large\\Program");  // so much that the journal is written anew, and this waits until it is needed
        for (int i = 0; i < 3000; ++i) put(*many, widen("v" + std::to_string(i)).c_str(), u"a value that takes some room in the journal");
        put(*make(u"\\REGISTRY\\USER\\" + kSid + u"_Classes\\.txt"), u"", name + u".txt");
        put(*make(u"\\REGISTRY\\USER\\" + kSid + u"_Classes\\" + name + u".txt\\shell\\open\\command"), u"", u"notepad++.exe");
        if (argc > 5) put(*make(kComputer + u"ComputerName"), u"ComputerName", widen(argv[5]));
        std::shared_ptr<RegNode> hive;
        if (reg_app_hive(root + "/app.dat", hive) == 0) put(*hive, u"Setting", u"kept");
    } else {
        for (const std::u16string& name : {std::u16string(u"Oriel"), former}) {
            show(kUser + name + u"\\Shell", u"Theme");
            show(kUser + name + u"\\Icons\\1280x800", u"VLC.lnk");
            show(kMachine + name, u"NativeImages");
        }
        show(kUser + u"VideoLAN\\VLC", u"Version");
        show(kUser + u"Large\\Program", u"v2999");
        std::shared_ptr<RegNode> n;
        if (reg_open(u"\\REGISTRY\\USER\\" + kSid + u"_Classes\\.txt", false, n) == 0) {
            const std::string type = text(*n, u"");
            std::printf(".txt opens with: %s, ", type.c_str());
            std::printf("%s\n", reg_open(u"\\REGISTRY\\USER\\" + kSid + u"_Classes\\" + widen(type) + u"\\shell\\open\\command", false, n) == 0 ? text(*n, u"").c_str() : "nothing");
        }
        show(kComputer + u"ComputerName", u"ComputerName");
        show(kComputer + u"ActiveComputerName", u"ComputerName");
        std::printf("programs see the computer as %s\n", narrow(computer_name()).c_str());
        std::shared_ptr<RegNode> hive;
        std::printf("a program's own hive: %s\n", reg_app_hive(root + "/app.dat", hive) == 0 ? text(*hive, u"Setting").c_str() : "cannot be opened");
    }
    std::fflush(stdout);
    std::_Exit(0);
}
